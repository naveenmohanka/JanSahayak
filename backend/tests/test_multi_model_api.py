"""Provider request and API contract coverage (never calls third-party services)."""
import json
from types import SimpleNamespace

import httpx
import pytest

from app.api import scheme_agent as api
from app.services import scheme_model_adapters as adapters
from app.services.scheme_model_config import GEMINI, GROQ, CLOUDFLARE, Route
from app.services.scheme_model_router import ModelRouter, RouteFailure
from scripts.ai_route_state import ROUTE_HEADER


def test_model_scope_requires_structured_matching_dimension():
    def error(*violations):
        return SimpleNamespace(details={"error":{"details":[{
            "@type":"type.googleapis.com/google.rpc.QuotaFailure","violations":list(violations)}]}})
    assert adapters.model_specific_quota(error({"quotaDimensions":{"model":GEMINI[0].model}}),GEMINI[0].model)
    assert not adapters.model_specific_quota(error({"quotaDimensions":{"model":GEMINI[0].model}},{}),GEMINI[0].model)
    assert not adapters.model_specific_quota(error({"quotaDimensions":"bad"}),GEMINI[0].model)
    assert not adapters.model_specific_quota(SimpleNamespace(details="private message"),GEMINI[0].model)


@pytest.mark.parametrize("route,key_var,base", [
    (GROQ,"GROQ_API_KEY","https://api.groq.com/openai/v1/chat/completions"),
    (CLOUDFLARE,"CLOUDFLARE_AI_TOKEN","https://api.cloudflare.com/client/v4/accounts/"+"a"*32+"/ai/v1/chat/completions"),
    (Route("openrouter_free","openrouter","qwen/example:free","qwen"),"OPENROUTER_API_KEY",
     "https://openrouter.ai/api/v1/chat/completions"),
])
def test_compatible_provider_fixed_endpoint_and_no_tools(monkeypatch,route,key_var,base):
    monkeypatch.setenv(key_var,"not-a-real-key")
    monkeypatch.setenv("CLOUDFLARE_ACCOUNT_ID","a"*32)
    calls=[]
    class Client:
        def __init__(self,**kw):
            assert kw["follow_redirects"] is False
            assert 0 < kw["timeout"] <= 55
        def __enter__(self): return self
        def __exit__(self,*args): pass
        def post(self,url,**kw):
            calls.append((url,kw))
            return httpx.Response(200,json={"choices":[{"message":{"content":'{"approved":false}'}}]})
    monkeypatch.setattr(adapters.httpx,"Client",Client)
    assert adapters.compatible_call(route,"Independent review","{}", "verify", 20)=={"approved":False}
    assert len(calls)==1 and calls[0][0]==base
    payload=calls[0][1]["json"]
    assert payload["model"]==route.model and payload["stream"] is False
    assert "tools" not in payload and "plugins" not in payload
    if route.provider=="openrouter":
        assert payload["provider"]=={"allow_fallbacks":False,"require_parameters":True}
        assert payload["model"].endswith(":free")


def test_compatible_paid_openrouter_is_rejected_before_network(monkeypatch):
    monkeypatch.setenv("OPENROUTER_API_KEY","test")
    route=Route("openrouter_free","openrouter","openai/gpt-oss-120b","gpt_oss")
    with pytest.raises(RouteFailure) as err:
        adapters.compatible_call(route,"system","{}","extract",20)
    assert err.value.kind=="configuration"


@pytest.mark.parametrize("code,kind",[(429,"rate_limited"),(503,"transient"),(402,"configuration"),
                                     (403,"configuration"),(413,"request_rejected"),(302,"invalid_response")])
def test_safe_provider_error_classification(code,kind):
    error=adapters.classify(code,httpx.Headers({"Retry-After":"120"}))
    assert error.kind==kind
    if code in (429,503):
        assert error.retry_after==120


def test_groq_oversize_skipped_no_source_truncation():
    assert adapters.fits(GROQ,"system","a"*1000,"extract")
    assert not adapters.fits(GROQ,"system","a"*10000,"extract")
    assert adapters.fits(CLOUDFLARE,"system","a"*10000,"extract")


@pytest.mark.parametrize("value",['{"approved":"true"}','{"approved":true,"extra":1}',"[]","invalid"])
def test_invalid_review_never_approves(value):
    with pytest.raises(RouteFailure):
        adapters.parse(value,"verify")


def test_api_authenticated_response_and_route_metadata(monkeypatch):
    monkeypatch.setattr(api,"authorize",lambda _:True)
    monkeypatch.setattr(api,"v3_enabled",lambda:True)
    monkeypatch.setattr(api,"ready_routes",lambda:list(GEMINI))
    monkeypatch.setattr(api,"MODEL_ROUTER",ModelRouter())
    calls=[]
    def invoke(route,system,encoded,stage,timeout):
        calls.append(route.id)
        if route==GEMINI[0]:
            raise RouteFailure("rate_limited",429,600,True)
        return {"approved":False}
    monkeypatch.setattr(api,"invoke",invoke)
    request=api.AgentRequest(stage="verify",candidate_name="Example scheme",document={"text":"untrusted"})
    response=api.analyze(request,"test",None,None)
    assert json.loads(response.body)=={"approved":False}
    assert calls==[r.id for r in GEMINI]
    meta=json.loads(response.headers[ROUTE_HEADER])
    assert meta["attempts"][-1]["kind"]=="ok"
    assert GEMINI[0].id in meta["cooldowns"]


def test_unauthorized_never_invokes_model(monkeypatch):
    monkeypatch.setattr(api,"authorize",lambda _:False)
    monkeypatch.setattr(api,"invoke",lambda *a: pytest.fail("Unauthorized AI request"))
    request=api.AgentRequest(stage="extract",candidate_name="Example scheme",document={"text":"untrusted"})
    with pytest.raises(api.HTTPException) as err:
        api.analyze(request,"bad",None,None)
    assert err.value.status_code==403


@pytest.mark.parametrize("route,stage,level,output",[
    (GEMINI[0],"extract","LOW",6500),
    (GEMINI[0],"verify","LOW",4096),
    (GEMINI[1],"extract","MINIMAL",6500),
    (GEMINI[1],"verify","LOW",4096),
])
def test_v3_gemini_uses_dedicated_key_and_closes_client(monkeypatch,route,stage,level,output):
    monkeypatch.setenv("GEMINI_API_KEY","legacy-key")
    monkeypatch.setenv("SCHEME_GEMINI_API_KEY","dedicated-key")
    calls=[]
    class Client:
        def __init__(self, **kw):
            assert kw["api_key"]=="dedicated-key"
            assert kw["http_options"].retry_options.attempts==1
            self.models=self
        def generate_content(self, **kw):
            assert kw["model"]==route.model
            assert kw["config"].thinking_config.thinking_level==level
            assert kw["config"].max_output_tokens==output
            assert kw["config"].response_mime_type=="application/json"
            calls.append("call")
            return SimpleNamespace(text='{"approved":true}')
        def close(self):
            calls.append("close")
    monkeypatch.setattr(adapters.genai,"Client",Client)
    assert adapters.gemini_call(route,"system","{}",stage,20)=={"approved":True}
    assert calls==["call","close"]


def test_smoke_reports_failed_stage_without_retry(monkeypatch,capsys):
    from scripts import evaluate_model_route as evaluator

    calls=[]
    monkeypatch.setattr(evaluator,"configured_routes",lambda:[GEMINI[0]])
    monkeypatch.setattr(evaluator.time,"sleep",lambda seconds:None)
    monkeypatch.setattr(evaluator.sys,"argv",["evaluate_model_route","--route",
                        "gemini_hydrogen","--confirm-free"])
    def invoke(route,system,encoded,stage,timeout):
        calls.append(stage)
        raise RouteFailure("transient",504)
    monkeypatch.setattr(evaluator,"invoke",invoke)
    assert evaluator.main()==1
    captured=capsys.readouterr()
    report=json.loads(captured.out)
    assert report["smoke_passed"] is False
    assert report["checks"][0]["case"]=="english"
    assert report["checks"][0]["step"]=="extract"
    assert report["checks"][0]["status"]==504
    assert report["checks"][0]["call_seconds"]>=0
    assert json.loads(captured.err)["step"]=="extract"
    assert calls==["extract"]


def test_groq_native_quote_references_resolve_to_exact_source(monkeypatch):
    from scripts import evaluate_model_route as evaluator
    from scripts.autonomous_validation import validate
    from datetime import date

    route=GROQ
    monkeypatch.setenv("GROQ_API_KEY","not-real")
    doc={"url":evaluator.URL,"heading":evaluator.NAME,
         "text":evaluator.NAME+". "+evaluator.EXAMPLES[1],"links":[]}
    row={"canonical_name":evaluator.NAME,"official_information_url":evaluator.URL}
    encoded=evaluator.payload("extract",doc)
    calls=[]
    class Client:
        def __init__(self,**kw): pass
        def __enter__(self): return self
        def __exit__(self,*args): pass
        def post(self,url,**kw):
            calls.append(kw["json"])
            marked=json.loads(kw["json"]["messages"][1]["content"])["document"]["text"]
            assert "[[Q3]] बिहार के निवासी विद्यालय में अध्ययनरत छात्र आवेदन कर सकते हैं।" in marked
            raw={"kind":"scheme","identity":evaluator.NAME,
                 "facts":{"description":["[[Q1]]"],"benefits":["[[Q2]]"],
                          "eligibility":["[[Q3]]"],"application_steps":["[[Q4]]"]},
                 "geography":{"level":"state","states":["Bihar"],"evidence":"[[Q3]]"},
                 "category":"education"}
            return httpx.Response(200,json={"choices":[{"message":{"content":json.dumps(raw)}}]})
    monkeypatch.setattr(adapters.httpx,"Client",Client)
    actual=adapters.compatible_call(route,evaluator.EXTRACT,encoded,"extract",20)
    facts,reason=validate(row,doc,actual,date.today())
    assert reason=="validated"
    assert facts["eligibility_evidence"]==["बिहार के निवासी विद्यालय में अध्ययनरत छात्र आवेदन कर सकते हैं।"]
    assert len(calls)==1
