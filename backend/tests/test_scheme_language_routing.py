import json
from unittest import TestCase
from app.services.scheme_language_routing import detect_script, prefer_language
from app.services.scheme_model_config import GEMINI, GROQ, HELIUM, configured_routes, ready_routes
from unittest.mock import patch


def payload(text):
    return json.dumps({"document":{"text":text}},ensure_ascii=False)


class LanguageRoutingTests(TestCase):
    def test_native_scripts(self):
        for text, script in [
            ("Eligible students may apply at the local welfare office.", "english"),
            ("बिहार के निवासी विद्यालय में अध्ययनरत छात्र आवेदन कर सकते हैं।", "devanagari"),
            ("ગુજરાત રાજ્યના વિદ્યાર્થીઓ અરજી કરી શકે છે અને સહાય મેળવી શકે છે.", "gujarati"),
            ("বাংলা ভাষায় শিক্ষার্থীদের জন্য সরকারি বৃত্তির আবেদন করা যাবে।", "bengali"),
        ]:
            self.assertEqual(detect_script(payload(text)), script)

    def test_order_and_fallback_preserve_all_routes(self):
        routes = [*GEMINI, GROQ, HELIUM]
        english = prefer_language(routes, payload("Eligible students may apply at the local welfare office."))
        hindi = prefer_language(routes, payload("बिहार के निवासी विद्यालय में अध्ययनरत छात्र आवेदन कर सकते हैं।"))
        self.assertEqual(english[0], GROQ)
        self.assertEqual(hindi[0], HELIUM)
        self.assertEqual(set(english), set(routes))
        self.assertEqual(set(hindi), set(routes))
        self.assertEqual(prefer_language([GROQ], payload("हिंदी में योजना का विवरण यहाँ दिया गया है।")), [GROQ])

    def test_unknown_and_weak_evidence_preserve_order(self):
        routes = [*GEMINI, GROQ]
        for encoded in ("invalid", payload(""), payload("नाम")):
            self.assertEqual(prefer_language(routes, encoded), routes)

    def test_helium_requires_opt_in_and_test(self):
        env = {"SCHEME_AGENT_FREE_PROVIDERS":"gemini","SCHEME_GEMINI_API_KEY":"test",
               "SCHEME_AGENT_TESTED_ROUTES":"gemini_helium"}
        with patch.dict("os.environ",env,clear=True):
            self.assertNotIn(HELIUM, configured_routes())
            self.assertEqual(ready_routes(), [])
            with patch.dict("os.environ",{"SCHEME_AGENT_ENABLE_HELIUM":"true"}):
                self.assertEqual(ready_routes(),[HELIUM])

    def test_provider_cutover_preserves_budget_and_new_pauses(self):
        from datetime import datetime, timezone
        from scripts.autonomous_queue import daily_budget
        now=datetime(2026,12,29,8,tzinfo=timezone.utc)
        def row(hour):
            return {"analysis":{"engine":"autonomous-v1","last_attempt":f"2026-12-29T0{hour}:00:00+00:00",
                "result":"provider_unavailable","diagnostics":{"provider_failure":{
                "kind":"rate_limited","stop_batch":True}}}}
        with patch.dict("os.environ",{"CATALOGUE_PROVIDER_CUTOVER":"2026-12-29T06:43:05+00:00"}):
            self.assertEqual(daily_budget([row(5)],now),(1,False))
            self.assertEqual(daily_budget([row(5),row(7)],now),(2,True))
