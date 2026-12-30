import unittest
from datetime import date

from scripts.structured_mp_evidence import structured_record, revision_retry
from scripts.autonomous_validation import validate

URL = "https://cmhelpline.mp.gov.in/KnowYourEntitleDetail.aspx?Schemeid=2"
TITLE = "कन्या साक्षरता प्रोत्साहन योजना (कक्षा 11वी)"


def fixture():
    candidate = {"canonical_name": "Girls Literacy Incentive Scheme",
                 "hf_import": {"state_hint": "Madhya Pradesh", "application_url_hint": URL}}
    document = {
        "url": URL, "heading": TITLE, "links": [],
        "text": (
            "मध्य प्रदेश शासन की प्रमुख योजनाएं योजना का नाम " + TITLE + " "
            "हितग्राही मूलक है या नही हाँ अधिकार क्षेत्र राज्य प्रवर्तित योजना "
            "योजना का उद्देश्य छात्राओं को शिक्षा में सहायता प्रदान करना है। "
            "लाभार्थी के लिए आवश्यक शर्ते / लाभार्थी चयन प्रक्रिया "
            "विद्यालय में अध्ययनरत छात्राएँ आवेदन कर सकती हैं। "
            "लाभार्थी वर्ग छात्राएँ योजना का क्षेत्र Urban and Rural "
            "आवेदन प्रक्रिया आवेदन पत्र विद्यालय में जमा करें। "
            "आवेदन शुल्क नहीं अपील नहीं "
            "अनुदान /ऋण/वित्तीय सहायता /पेंशन/लाभ की राशि प्रोत्साहन राशि रू 3000 "
            "हितग्राहियों को राशि के भुगतान की प्रक्रिया बैंक द्वारा"
        ),
    }
    return candidate, document


class StructuredMPTests(unittest.TestCase):
    def test_labelled_record_passes_existing_evidence_gates(self):
        candidate, document = fixture()
        raw = structured_record(candidate, document)
        self.assertIsNotNone(raw)
        facts, reason = validate(candidate, document, raw, date(2026, 12, 29))
        self.assertEqual(reason, "validated")
        self.assertEqual(facts["applicable_states"], ["madhya pradesh"])
        self.assertEqual(facts["benefits"], ["प्रोत्साहन राशि रू 3000"])

    def test_reviewed_failed_record_gets_one_revision_retry(self):
        candidate, _ = fixture()
        previous = {"result": "scope_unknown"}
        self.assertTrue(revision_retry(candidate, previous))
        previous["structured_mp_revision"] = "mp-labelled-v1"
        self.assertFalse(revision_retry(candidate, previous))
        previous.pop("structured_mp_revision")
        previous["result"] = "provider_unavailable"
        self.assertFalse(revision_retry(candidate, previous))

    def test_unreviewed_or_mismatched_source_is_not_used(self):
        candidate, document = fixture()
        candidate["hf_import"]["application_url_hint"] = "https://example.gov.in/"
        self.assertIsNone(structured_record(candidate, document))

    def test_missing_duplicate_or_wrong_scope_fields_fall_back(self):
        for old, new in [
            ("आवेदन प्रक्रिया", "अन्य जानकारी"),
            ("आवेदन प्रक्रिया", "आवेदन प्रक्रिया आवेदन प्रक्रिया"),
            ("अधिकार क्षेत्र राज्य प्रवर्तित योजना", "अधिकार क्षेत्र अन्य"),
        ]:
            candidate, document = fixture()
            document["text"] = document["text"].replace(old, new)
            self.assertIsNone(structured_record(candidate, document))


if __name__ == "__main__":
    unittest.main()
