# AI accuracy evaluation

Run from the backend repository root after installing requirements.

```bash
python -m scripts.evaluate_ai --output ai-evaluation.json
python -m pytest -q tests/test_ai_evaluation.py
```

The default run uses the versioned bundled catalogue and disables provider and database access. The 18 labelled queries cover English, Hindi and Hinglish. Reports include hit rate at 3, mean recall at 3, mean reciprocal rank at 3, per-language scores, returned IDs and unsafe results. Labels identify acceptable schemes for retrieval, not eligibility or currently open applications.

For an optional provider-enabled run, configure the existing Gemini environment variables and run `python -m scripts.evaluate_ai --live --output ai-live-evaluation.json`. This can incur provider charges and send the public test queries and scheme text to Gemini. The report records each query's search mode to distinguish fallback from provider-assisted results.

Tests also exercise incomplete eligibility, deadline boundaries, unverified windows, unsafe links and source-grounded document retrieval. The benchmark is a small curated regression set. It does not measure all real-world queries, answer factuality across every scheme, or production latency. Review labels when the catalogue changes. Human review is needed for broader accuracy claims.
