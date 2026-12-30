from copy import deepcopy

from scripts.catalogue_duplicates import is_duplicate, review_pairs
from scripts.autonomous_catalogue import apply_result
from tests.test_autonomous_scheme_engine import TODAY


def scheme(identifier, name, state="Bihar", **kwargs):
    return {"canonical_id": identifier, "canonical_name": name, "classification": "VERIFIED_SCHEME",
            "applicable_states": [state], "category": "employment", **kwargs}


def test_spelling_and_matching_initials_enter_review_and_keep_original():
    a = scheme("a", "Mukhyamantri Nischay Swayam Sahayata Bhatta Yojna")
    b = scheme("b", "Mukhyamantri Nishchay Swayam Sahayata Bhatta Yojana (MNSSBY)", "bihar")
    originals = deepcopy([a, b])
    assert review_pairs([b, a]) == [{"ids": ["a", "b"], "reason": "spelling"}]
    assert [a, b] == originals
    assert not is_duplicate(a, [{**b, "applicable_states": ["Goa"]}])
    assert not is_duplicate(a, [{**b, "applicable_districts": ["Patna"]}])
    assert not is_duplicate(a, [{**b, "canonical_name": b["canonical_name"].replace("MNSSBY", "MBA")}])
    record = apply_result({**a, "classification": "DISCOVERY_CANDIDATE"}, {"category": "employment"},
                          "approved", {}, [b], TODAY, TODAY.isoformat())
    assert record["classification"] == "NEEDS_REVIEW"
    assert record["analysis"]["result"] == "possible_duplicate"
    assert record["analysis"]["related_id"] == "b"


def test_similar_titles_also_require_matching_long_passage_category_and_scope():
    description = ("Under this scheme, a scheme for providing financial assistance for group marriage "
                   "of destitute, poor / widowed / abandoned families.")
    def mp(identifier, name):
        return scheme(identifier, name, "Madhya Pradesh", description=description, category="social_security")
    a = mp("a", "Chief Minister Kananya Vivah Yojana")
    b = mp("b", "Chief Minister Kanya Vivah/Nikaah Yojana")
    assert review_pairs([a, b]) == [{"ids": ["a", "b"], "reason": "shared_text"}]
    assert is_duplicate(a, [b]) == "b"
    for change in ({"description": "Different scheme."}, {"applicable_states": ["Bihar"]},
                   {"category": "education"}, {"canonical_name": b["canonical_name"] + " 2"}):
        assert not is_duplicate(a, [{**b, **change}])
    assert not is_duplicate(a, [a])


def test_audit_deduplicates_aliases_and_limits_output():
    values = [scheme(str(i), "Example Government Welfare Scheme", alternate_names=["Other name"])
              for i in range(5)]
    assert len(review_pairs(values)) == 10
    assert len(review_pairs(values, limit=3)) == 3
