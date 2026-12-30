# District source recovery (2026-12-26)

The preceding public feed reported 30 district indexes as changed HTML. A bounded recheck of those 30 public HTTPS indexes found 27 explicit empty messages in the main scheme listing and 3 with detail cards not recognized by the previous adapter. Replaying the fetched HTML with the updated parser recovered 16 candidate links (Shivamogga 4; Churachandpur 2; Umaria 10).

The two legacy/canonical host mappings are explicitly allowlisted: Shimoga to Shivamogga and Umaria MP to Umaria NIC. Both old indexes link to the new official detail hosts. No arbitrary cross-host redirect or detail URL is accepted. Source IDs retain the configured original publisher URL. The existing View Details pattern remains; View All and Hindi विवरण देखें are accepted only in the scheme page main section with an H1 Schemes heading and a valid official detail path.

An exact no-scheme marker in the main listing's paragraph is an explicit empty index, not a parser failure. Other unknown markup remains a changed-HTML failure. Public feed reports explicit_empty_sources and readable_indexes separately from successful (publishers with listings). Empty sources do not increase listing coverage; existing previous sightings retain the existing retention behavior. The review queue flags empty indexes for alternate departmental source discovery. The 16 sightings are candidates only; aggregate pages are not individual verified schemes, and current application availability is not implied.

Official evidence:
- https://shimoga.nic.in/en/schemes/ and https://shivamogga.nic.in/en/scheme/anila-yojane/
- https://umaria.mp.gov.in/schemes/ and https://umaria.nic.in/en/scheme/rural-development-schemes/
- https://churachandpur.nic.in/schemes/
- https://surat.nic.in/schemes/ and https://nainital.nic.in/schemes/ (explicit empty listing examples).
