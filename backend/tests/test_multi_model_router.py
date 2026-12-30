"""Offline acceptance coverage for the five-route router; no live API calls."""
import json
import os
import time
from unittest import TestCase
from unittest.mock import patch

from app.services.scheme_model_config import GEMINI, GROQ, CLOUDFLARE, Route, configured_routes, ready_routes, v3_enabled
from app.services.scheme_model_router import ModelRouter, RouteFailure, RouterFailure
from scripts.ai_route_state import (ROUTE_HEADER, COOLDOWN_HEADER, FAMILY_HEADER,
    observe_route, request_headers, restore_cooldowns, route_summary, active_cooldowns)

OPENROUTER = Route("openrouter_free", "openrouter", "qwen/example:free", "qwen")
ROUTES = [*GEMINI, GROQ, CLOUDFLARE, OPENROUTER]
NOW = 1798516800
FREE_ENV = {"SCHEME_AGENT_V3_ENABLED":"true", "SCHEME_AGENT_FREE_PROVIDERS":"gemini,groq,cloudflare,openrouter",
    "SCHEME_GEMINI_API_KEY":"test", "GROQ_API_KEY":"test", "CLOUDFLARE_AI_TOKEN":"test",
    "CLOUDFLARE_ACCOUNT_ID":"a"*32, "OPENROUTER_API_KEY":"test",
    "SCHEME_OPENROUTER_MODEL":"qwen/example:free",
    "SCHEME_AGENT_TESTED_ROUTES":",".join(r.id for r in ROUTES)}


class RouterTests(TestCase):
    def setUp(self):
        self.router = ModelRouter()
        self.calls = []
        self.now = NOW

    def run_route(self, failures=None, stage="extract", routes=ROUTES, **kwargs):
        failures = failures or {}
        def invoke(route, timeout):
            self.calls.append(route.id)
            self.assertGreater(timeout, 0)
            decision = failures.get(route.id)
            if isinstance(decision, RouteFailure):
                raise decision
            return decision if decision is not None else {"approved": True}
        return self.router.run(routes, invoke, stage=stage, clock=lambda:self.now,
                               monotonic=lambda:0, **kwargs)

    def test_exact_priority_and_failover(self):
        failures = {r.id:RouteFailure("rate_limited",429,600,True) for r in ROUTES[:-1]}
        result, meta = self.run_route(failures)
        self.assertEqual(self.calls, [r.id for r in ROUTES])
        self.assertTrue(result["approved"])
        self.assertEqual(len(meta["cooldowns"]),4)
        self.assertEqual(len(meta["attempts"]),5)

    def test_local_rpm_cap_switches_to_flash_before_provider_429(self):
        for _ in range(5):
            self.run_route()
        self.calls.clear()
        _, meta = self.run_route()
        self.assertEqual(self.calls,[GEMINI[1].id])
        self.assertEqual(meta["cooldowns"][GEMINI[0].id],NOW+62)
        self.now += 63
        self.calls.clear()
        self.run_route()
        self.assertEqual(self.calls,[GEMINI[0].id])

    def test_project_quota_skips_same_provider(self):
        _, meta = self.run_route({GEMINI[0].id:RouteFailure("rate_limited",429,600)})
        self.assertEqual(self.calls,[GEMINI[0].id,GROQ.id])
        self.assertEqual(meta["cooldowns"][GEMINI[1].id],NOW+600)

    def test_model_specific_quota_allows_flash(self):
        self.run_route({GEMINI[0].id:RouteFailure("rate_limited",429,600,True)})
        self.assertEqual(self.calls,[GEMINI[0].id,GEMINI[1].id])

    def test_same_route_not_retried_until_cooldown_expires(self):
        self.run_route({GEMINI[0].id:RouteFailure("rate_limited",429,600,True)})
        self.calls.clear()
        self.run_route()
        self.assertEqual(self.calls,[GEMINI[1].id])
        self.calls.clear();self.now += 601
        self.run_route()
        self.assertEqual(self.calls,[GEMINI[0].id])

    def test_retry_after_persisted_across_backend_restart(self):
        _, meta = self.run_route({GEMINI[0].id:RouteFailure("rate_limited",429,3600)})
        self.router = ModelRouter();self.calls.clear()
        self.run_route(incoming=meta["cooldowns"])
        self.assertEqual(self.calls,[GROQ.id])

    def test_all_routes_paused_returns_earliest_retry(self):
        waits = {r.id: NOW + 90 + i*100 for i,r in enumerate(ROUTES)}
        with self.assertRaises(RouterFailure) as ctx:
            self.run_route(incoming=waits)
        self.assertEqual(self.calls,[])
        self.assertEqual(ctx.exception.failure.kind,"rate_limited")
        self.assertEqual(ctx.exception.failure.retry_after,90)

    def test_provider_configuration_failure_falls_back_but_never_pays(self):
        self.run_route({GEMINI[0].id:RouteFailure("configuration",402)})
        self.assertEqual(self.calls,[GEMINI[0].id,GEMINI[1].id])

    def test_verification_prefers_distinct_family_and_never_model_shops(self):
        result,_=self.run_route({GROQ.id:{"approved":False}}, stage="verify", extracted_families=["gemini"])
        self.assertFalse(result["approved"])
        self.assertEqual(self.calls,[GROQ.id])
        self.calls.clear()
        self.run_route(stage="verify", extracted_families=["gpt_oss"])
        self.assertEqual(self.calls,[GEMINI[0].id])

    def test_verification_same_family_allowed_if_only_route(self):
        self.run_route(stage="verify",routes=GEMINI,extracted_families=["gemini"])
        self.assertEqual(self.calls,[GEMINI[0].id])

    def test_no_fallback_for_ambiguous_errors_or_invalid_results(self):
        for kind in ("transport_unknown","invalid_response","request_rejected"):
            self.calls.clear()
            with self.assertRaises(RouterFailure):
                self.run_route({GEMINI[0].id:RouteFailure(kind)})
            self.assertEqual(self.calls,[GEMINI[0].id])

    def test_empty_router_fails_closed(self):
        with self.assertRaises(RouterFailure) as ctx:
            self.run_route(routes=[])
        self.assertEqual(ctx.exception.failure.kind,"configuration")

    def test_unknown_cooldowns_not_accepted(self):
        self.run_route(incoming={"unknown":NOW+100,"gemini_hydrogen":"not integer",
                                 "gemini_flash_lite":NOW+500*86400})
        self.assertEqual(self.calls,[GEMINI[0].id])

    def test_time_budget_stops_before_second_slow_attempt(self):
        ticks = iter([0,0,0,60,60])
        def slow(route,timeout):
            self.calls.append(route.id)
            raise RouteFailure("transient",503)
        with self.assertRaises(RouterFailure):
            self.router.run(ROUTES,slow,stage="extract",clock=lambda:NOW,monotonic=lambda:next(ticks))
        self.assertEqual(self.calls,[GEMINI[0].id])

    def test_cooldowns_measured_after_call(self):
        def slow(route,timeout):
            self.calls.append(route.id)
            if route==GEMINI[0]:
                self.now += 40
                raise RouteFailure("rate_limited",429,120,True)
            return {"kind":"unknown"}
        _,meta=self.router.run(ROUTES,slow,stage="extract",clock=lambda:self.now,monotonic=lambda:0)
        self.assertEqual(meta["cooldowns"][GEMINI[0].id],NOW+40+120)


class ConfigurationTests(TestCase):
    def test_existing_legacy_is_default(self):
        with patch.dict(os.environ,{},clear=True):
            self.assertFalse(v3_enabled())
            self.assertEqual(ready_routes(),[])

    def test_all_routes_require_credentials_attestation_and_test(self):
        with patch.dict(os.environ,FREE_ENV,clear=True):
            self.assertTrue(v3_enabled())
            self.assertEqual(ready_routes(),ROUTES)
            del os.environ["GROQ_API_KEY"]
            self.assertNotIn(GROQ,ready_routes())
            os.environ["SCHEME_AGENT_FREE_PROVIDERS"]="gemini"
            self.assertEqual(ready_routes(),list(GEMINI))
            os.environ["SCHEME_AGENT_TESTED_ROUTES"]=GEMINI[0].id
            self.assertEqual(ready_routes(),[GEMINI[0]])
            self.assertEqual(configured_routes(),list(GEMINI))

    def test_legacy_mitra_key_never_enables_v3_gemini(self):
        with patch.dict(os.environ,FREE_ENV,clear=True):
            del os.environ["SCHEME_GEMINI_API_KEY"]
            os.environ["GEMINI_API_KEY"]="legacy-mitra-key"
            self.assertFalse(any(route.provider=="gemini" for route in ready_routes()))

    def test_no_paid_or_random_openrouter_model(self):
        with patch.dict(os.environ,FREE_ENV,clear=True):
            for model in ("openrouter/free","openai/gpt-oss-120b","qwen/example:paid","https://evil.example/free"):
                os.environ["SCHEME_OPENROUTER_MODEL"]=model
                self.assertNotIn("openrouter_free",[route.id for route in ready_routes()])


class MetadataTests(TestCase):
    def tearDown(self):
        active_cooldowns.clear()

    def test_worker_persists_and_restores_safe_state(self):
        until=int(time.time())+3600
        meta={"attempts":[{"route":GEMINI[0].id,"kind":"rate_limited","family":"gemini","elapsed_ms":99},
                          {"route":GROQ.id,"kind":"ok","family":"gpt_oss","elapsed_ms":200}],
              "cooldowns":{GEMINI[0].id:until,"unexpected-secret":until}}
        diagnostics={}
        observe_route({ROUTE_HEADER:json.dumps(meta)},"extract",diagnostics)
        self.assertEqual(diagnostics["route_cooldowns"],{GEMINI[0].id:until})
        rows=[{"analysis":{"diagnostics":diagnostics}}]
        active_cooldowns.clear();restore_cooldowns(rows)
        headers=request_headers("verify",diagnostics)
        self.assertEqual(json.loads(headers[COOLDOWN_HEADER]),{GEMINI[0].id:until})
        self.assertEqual(json.loads(headers[FAMILY_HEADER]),["gpt_oss"])

    def test_safe_report_counts_only_published_verified_candidates(self):
        diagnostics={"route_events":[{"route":GROQ.id,"kind":"ok","stage":"extract","elapsed_ms":50},
                                     {"route":GEMINI[0].id,"kind":"ok","stage":"verify","elapsed_ms":70}]}
        report=route_summary([{"analysis":{"result":"approved","diagnostics":diagnostics}},
                              {"analysis":{"result":"possible_duplicate","diagnostics":diagnostics}}])
        self.assertEqual(report[GEMINI[0].id]["published"],1)
        self.assertEqual(report[GEMINI[0].id]["verify_ok"],2)
        self.assertEqual(report[GROQ.id]["extract_ok"],2)
        self.assertNotIn("published",report[GROQ.id])

    def test_legacy_no_metadata(self):
        diagnostics={}
        observe_route({},"extract",diagnostics)
        self.assertEqual(diagnostics,{})
