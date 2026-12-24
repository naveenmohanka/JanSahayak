import unittest
from verify_live_backend import check_health, check_public_catalogue, check_openapi

class ReleaseVerifierTest(unittest.TestCase):
    def test_health_checks_exact_revision(self):
        live = {"status": "healthy", "capabilities": ["farmer_profile_v1"], "revision": "a" * 40}
        check_health(live, "a" * 40)
        with self.assertRaises(ValueError):
            check_health(live, "b" * 40)
        check_health(live, "")

    def test_catalogue_rejects_personal_status(self):
        entries = [{"scheme_id": id, "status": "active", "eligibility_status": "UNKNOWN", "condition_results": []}
                   for id in ("PM-KISAN-001", "PMFBY-001")]
        response = {"schemes": entries, "total_schemes": 2}
        check_public_catalogue(response)
        entries[0]["eligibility_status"] = "MET"
        with self.assertRaises(ValueError):
            check_public_catalogue(response)

    def test_openapi_contract(self):
        schema = {"components": {"schemas": {k: {"properties": {"farmer_profile": {}}} for k in ("UserDetails", "MitraChatRequest")}}}
        check_openapi(schema)
        del schema["components"]["schemas"]["MitraChatRequest"]["properties"]["farmer_profile"]
        with self.assertRaises(ValueError):
            check_openapi(schema)

if __name__ == "__main__":
    unittest.main()
