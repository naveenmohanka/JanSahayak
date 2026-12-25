"""Public regional indexes. A listing is not evidence of open applications."""
import hashlib
import re
from html.parser import HTMLParser

ASSAM = "https://labour.assam.gov.in/schemes-list-page"
RAJ = "https://janaadhaar.rajasthan.gov.in/content/raj/janaadhaar/en/performance-dashboard/State_Schemes_Notified_Under_Aadhaar_Act.html"
RAJ_INTEGRATED = "https://janaadhaar.rajasthan.gov.in/content/raj/janaadhaar/en/performance-dashboard/jan-aadhaar-services1.html"
UTL = "https://lakshadweep.gov.in/departments/social-welfare-and-tribal-affairs/"
GAJ = "https://gajapati.odisha.gov.in/en/departments/district-social-security-office"
DHE = "https://dhenkanal.odisha.gov.in/en/departments/district-social-security-office"
CHD = "https://rtsc.chd.gov.in/index.php/notified_service"
# Independent public detail pages, not an API or an assertion of availability.
RAJ_DETAILS = {
    "https://www.myscheme.gov.in/schemes/adbtvs": "Ambedkar DBT Voucher Scheme",
    "https://www.myscheme.gov.in/schemes/cwhsrgw": "Construction of Water Harvesting Structure and Recharging of Ground Water",
    "https://www.myscheme.gov.in/schemes/tuk-chterts": "Transgender Utthan Kosh - College/Higher/Technical Educational Fees Refund for Transgender Students",
}
REGIONS = {
    **dict.fromkeys(RAJ_DETAILS, "myScheme, Rajasthan"),
    ASSAM: "Labour and Welfare, Assam",
    RAJ: "Jan Aadhaar notifications, Rajasthan",
    RAJ_INTEGRATED: "Jan Aadhaar integrated schemes, Rajasthan",
    UTL: "Social Welfare and Tribal Affairs, Lakshadweep",
    GAJ: "Gajapati, Odisha",
    DHE: "Dhenkanal, Odisha",
    CHD: "Notified benefit services, Chandigarh",
}
BENEFIT = re.compile(r"pension|scholarship|financial (?:aid|assistance)|maternity benefit|"
                     r"family benefit|marriage allowance|rehabilitation scheme|"
                     r"subsidy|yojana|yojna|welfare scheme|stipend", re.I)


class RegionalIndex(HTMLParser):
    def __init__(self, source):
        super().__init__()
        self.source = source
        self.rows = {}
        self.cells = []
        self.cell = None
        self.skip = False

    def add(self, name, department):
        name = " ".join(name.split()).strip(" :")
        if not 5 <= len(name) <= 240 or not name.isprintable():
            return
        key = self.source + "|" + name.casefold()
        uid = hashlib.sha256(key.encode()).hexdigest()[:24]
        self.rows[uid] = dict(source_id=uid, name=name, department=department,
                              listed_url=self.source, review_status="needs_review")

    def handle_starttag(self, tag, attrs):
        if tag in ("style", "script"):
            self.skip = True
        if tag == "tr":
            self.cells = []
        if tag == "td":
            self.cell = []

    def handle_endtag(self, tag):
        if tag in ("style", "script"):
            self.skip = False
        if tag == "td" and self.cell is not None:
            self.cells.append(" ".join(self.cell).strip())
            self.cell = None
        c = self.cells
        if tag != "tr":
            return
        if self.source == RAJ_INTEGRATED:
            if len(c) >= 3 and c[0].rstrip(".").isdigit():
                self.add(c[2], c[1])
            return
        if len(c) < 5 or not c[0].rstrip(".").isdigit():
            return
        if self.source == RAJ and re.search(r"\b20\d\d\b", c[3]):
            self.add(c[2], c[1])
        if self.source == CHD and BENEFIT.search(c[1]) and not re.search(
                r"certificate|correction|duplicate|grievance|refund|arrears|revision|"
                r"medical examination|attestation|any other related|cases to be submitted|various welfare schemes|government employee|retired employee|change of", c[1], re.I):
            self.add(c[1], c[2])

    def handle_data(self, data):
        if self.skip:
            return
        s = " ".join(data.split())
        if self.cell is not None and s:
            self.cell.append(s)
        if self.source in (RAJ, RAJ_INTEGRATED, CHD) or not BENEFIT.search(s) or len(s) > 110:
            return
        s = re.sub(r"^\d+(?:\.\d+)*[.)]?\s+", "", s)
        if self.source == GAJ and not s.isupper():
            return
        if self.source == DHE and not re.match(r"^(Madhu Babu|Indira Gandhi|National)", s, re.I):
            return
        if self.source == UTL and not re.match(
                r"^(UTL State|Marriage Allowance|Deendayal|Financial Assistance)", s, re.I):
            return
        if self.source == ASSAM and not re.search(r"(yojana|welfare scheme)$", s, re.I):
            return
        if self.source == DHE:
            s = re.sub(r"\s*\([A-Z]+\)$", "", s.rstrip(" &"))
        if not s.endswith("."):
            self.add(s, REGIONS[self.source])


def regional_rows(url, html):
    parser = RegionalIndex(url)
    if url in RAJ_DETAILS:
        title = RAJ_DETAILS[url]
        visible = " ".join(re.sub(r"<[^>]*>", " ", html).split()).casefold()
        if title.casefold() not in visible or "rajasthan" not in visible:
            raise ValueError("Unconfirmed myScheme title or region")
        parser.add(title, REGIONS[url])
        return list(parser.rows.values())
    parser.feed(html)
    parser.close()
    if not parser.rows:
        raise ValueError("No recognized benefit titles")
    return list(parser.rows.values())
