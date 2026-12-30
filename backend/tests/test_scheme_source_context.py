import json
from unittest import TestCase
from app.services.scheme_source_context import bounded_context


class SourceContextTests(TestCase):
    def request(self, text, claims=None):
        return json.dumps({"candidate_name":"Student Grant","document":{"text":text},
                           "claims":claims},ensure_ascii=False)

    def test_small_unchanged(self):
        encoded=self.request("Student Grant is available.")
        self.assertEqual(bounded_context("sys",encoded,"extract",5400),("sys",encoded))

    def test_large_source_keeps_relevant_original_sentences(self):
        text="Student Grant supports students. " + "Unrelated navigation material. "*500 + \
             "Eligible residents of Bihar may apply. Submit the form at the office."
        system,encoded=bounded_context("sys",self.request(text),"extract",1500)
        result=json.loads(encoded)["document"]["text"]
        self.assertLessEqual(len((system+encoded).encode()),1500)
        self.assertIn("Eligible residents of Bihar may apply.",result)
        self.assertIn("Submit the form at the office.",result)

    def test_verification_requires_all_claim_quotes_to_fit(self):
        quote="Eligible residents of Bihar may apply."
        text="Student Grant. " + "Unrelated navigation material. "*500 + quote
        result=bounded_context("sys",self.request(text,{"eligibility":[quote]}),"verify",1500)
        self.assertIn(quote,json.loads(result[1])["document"]["text"])
        self.assertIsNone(bounded_context("sys",self.request(text,{"eligibility":["Invented claim"]}),"verify",1500))

    def test_large_metadata_and_unpunctuated_text(self):
        text="Student Grant " + ("navigation " * 1500) + "Eligible residents of Bihar may apply."
        data=json.loads(self.request(text))
        data["document"]["links"]=[{"url":"https://example.gov.in/"+"x"*1000}]*20
        data["document"]["evidence_hints"]={"eligibility":["x"*10000]}
        result=bounded_context("sys",json.dumps(data),"extract",2000)
        self.assertIsNotNone(result)
        self.assertIn("Eligible residents of Bihar may apply.",json.loads(result[1])["document"]["text"])
