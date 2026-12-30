import json
from unittest import TestCase

from app.services.scheme_quote_refs import mark_document, resolve_quotes


class QuoteReferenceTests(TestCase):
    def encode(self,text):
        return json.dumps({"document":{"text":text,"links":[]}},ensure_ascii=False)

    def test_marker_uses_original_exact_sentence(self):
        source="Example Scheme. बिहार के निवासी विद्यालय में अध्ययनरत छात्र आवेदन कर सकते हैं।"
        system,encoded,refs=mark_document("System",self.encode(source),5400)
        expected="बिहार के निवासी विद्यालय में अध्ययनरत छात्र आवेदन कर सकते हैं।"
        self.assertEqual(refs,{"[[Q1]]":expected})
        self.assertIn(source.split(". ")[0],encoded)
        result={"identity":"[[Q1]]", "facts":{"eligibility":["[[Q1]]","[[Q999]]"],"documents":[]},
                "geography":{"evidence":"[[Q1]]"}, "application_url":"[[Q1]]"}
        result=resolve_quotes(result,refs)
        self.assertEqual(result["facts"]["eligibility"],[expected,"[[Q999]]"])
        self.assertEqual(result["geography"]["evidence"],expected)
        self.assertEqual(result["identity"],"[[Q1]]")
        self.assertEqual(result["application_url"],"[[Q1]]")

    def test_marker_collision_and_oversize_preserve_original(self):
        for source,cap in (("बिहार के निवासी छात्र आवेदन कर सकते हैं। [[Q1]]",5400),
                           ("बिहार के निवासी छात्र आवेदन कर सकते हैं।",100)):
            original=self.encode(source)
            self.assertEqual(mark_document("System",original,cap),("System",original,{}))

    def test_existing_english_payload_unchanged(self):
        original=self.encode("Eligible residents can apply through the official office.")
        self.assertEqual(mark_document("System",original,5400),("System",original,{}))

    def test_no_source_truncation_including_long_paragraph(self):
        text="नाम। "+("विवरण "*125)+"। बिहार के निवासी छात्र आवेदन कर सकते हैं।"
        _,encoded,refs=mark_document("System",self.encode(text),5400)
        marked=json.loads(encoded)["document"]["text"]
        for marker in refs:
            marked=marked.replace(marker+" ","")
        self.assertEqual(marked,text)

    def test_reported_typo_only_source_reference_can_recover_it(self):
        from datetime import date
        from scripts.autonomous_validation import validate
        name="Synthetic Student Assistance Scheme"
        url="https://example.gov.in/synthetic/student"
        description="योजना का उद्देश्य जरूरतमंद छात्रों को शिक्षा में सहायता देना है।"
        benefits="योजना के अंतर्गत प्रति माह 500 रुपये की छात्रवृत्ति दी जाती है।"
        original="बिहार के निवासी विद्यालय में अध्ययनरत छात्र आवेदन कर सकते हैं।"
        typo=original.replace("अध्ययनरत","अध्यनरत")
        steps="आवेदन पत्र स्थानीय कल्याण कार्यालय में जमा करें।"
        doc={"url":url,"heading":name,"text":" ".join([name,description,benefits,original,steps]),"links":[]}
        row={"canonical_name":name,"official_information_url":url}
        raw={"kind":"scheme","identity":name,
             "facts":{"description":[description],"benefits":[benefits],
                      "eligibility":[typo],"application_steps":[steps]},
             "geography":{"level":"state","states":["Bihar"],"evidence":typo}}
        self.assertEqual(validate(row,doc,raw,date.today()),(None,"insufficient_core_evidence"))
        _,_,refs=mark_document("System",self.encode(doc["text"]),5400)
        chosen=next(key for key,value in refs.items() if value==original)
        raw["facts"]["eligibility"]=[chosen]
        raw["geography"]["evidence"]=chosen
        facts,reason=validate(row,doc,resolve_quotes(raw,refs),date.today())
        self.assertEqual(reason,"validated")
        self.assertEqual(facts["eligibility_evidence"],[original])
