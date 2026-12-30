# Catalogue load testing

Run from the backend root:

```bash
python -m scripts.load_catalogue --records 6000 --workers 4 --requests 8
```

The benchmark exercises the actual local ranking path using synthetic records. It reports latency, throughput, peak process memory and whether the 5,000-record search cap was reached. CI runs both 5,000 and 6,000 records and saves JSON reports.

This benchmark excludes PostgreSQL, network, Gemini, Android rendering and production traffic. The 6,000-record run verifies the existing search cap and reports truncation. It does not establish production capacity. A representative staging database and controlled HTTP load test are needed to measure end-to-end throughput.

Document guidance for PMJDY, PMJJBY and PMSBY is linked to official forms. It is partial and conditional. Bank requirements and permitted KYC alternatives must be confirmed with the institution. Existing document lists are preserved.
