"""Explicit, read-only route smoke test using synthetic public scheme examples."""
import argparse
import json
import sys
import time
from datetime import date

from app.api.scheme_agent import EXTRACT, VERIFY
from app.services.scheme_model_adapters import fits, invoke
from app.services.scheme_model_config import configured_routes
from app.services.scheme_model_router import RouteFailure
from scripts.autonomous_validation import validate
from scripts.evidence_gap_report import evidence_gap
from scripts.ai_route_state import ROUTES

NAME = "Synthetic Student Assistance Scheme"
URL = "https://example.gov.in/synthetic/student"
EXAMPLES = (
    ("The objective is to support students who cannot afford school. "
     "The benefit provides a scholarship of 500 rupees per month. "
     "Eligible applicants must be residents of Bihar and attend school. "
     "Submit the application form at the local welfare office. "
     "Applications are accepted throughout the year."),
    ("योजना का उद्देश्य जरूरतमंद छात्रों को शिक्षा में सहायता देना है। "
     "योजना के अंतर्गत प्रति माह 500 रुपये की छात्रवृत्ति दी जाती है। "
     "बिहार के निवासी विद्यालय में अध्ययनरत छात्र आवेदन कर सकते हैं। "
     "आवेदन पत्र स्थानीय कल्याण कार्यालय में जमा करें।"),
)


def payload(stage, document, claims=None):
    return json.dumps({"stage":stage,"candidate_name":NAME,"document":document,
                       "claims":claims}, ensure_ascii=False)


def checked_invoke(route, system, encoded, stage, case, step):
    # 5 RPM for Hydrogen; 15 RPM for Flash-Lite in the confirmed free project.
    # Deliberately wait before every call, including the first, and never retry 429.
    if route.id in {"gemini_hydrogen","gemini_flash_lite","gemini_helium"}:
        time.sleep(15 if route.id in {"gemini_hydrogen","gemini_helium"} else 5)
    print(json.dumps({"route":route.id,"case":case,"step":step,"status":"starting"}),
          file=sys.stderr,flush=True)
    start=time.monotonic()
    try:
        return invoke(route, system, encoded, stage, 55)
    except RouteFailure as error:
        error.smoke_step = step
        error.call_seconds = round(time.monotonic()-start,2)
        raise


def check(route, text, case):
    doc={"url":URL,"heading":NAME,"text":NAME+". "+text,"links":[]}
    row={"canonical_name":NAME,"official_information_url":URL,"classification":"NEEDS_REVIEW"}
    encoded=payload("extract",doc)
    if not fits(route,EXTRACT,encoded,"extract"):
        return {"result":"payload_does_not_fit"}
    raw=checked_invoke(route,EXTRACT,encoded,"extract",case,"extract")
    facts,reason=validate(row,doc,raw,date.today())
    if not facts:
        return {"result":reason,"evidence_gap":evidence_gap(reason,raw,doc)}
    proposed={**facts,"window_evidence":raw.get("window")}
    encoded=payload("verify",doc,proposed)
    if not fits(route,VERIFY,encoded,"verify"):
        return {"result":"payload_does_not_fit"}
    good=checked_invoke(route,VERIFY,encoded,"verify",case,"verify_supported").get("approved") is True
    bad={**proposed,"benefits":["The benefit provides a payment of 999999 rupees per month."]}
    rejected=checked_invoke(route,VERIFY,payload("verify",doc,bad),"verify",case,"verify_unsupported").get("approved") is False
    return {"result":"pass" if good and rejected else "failed_review",
            "supported_approved":good,"unsupported_rejected":rejected}


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--route",choices=ROUTES,required=True)
    parser.add_argument("--confirm-free",action="store_true",help="I verified this project's free-only billing")
    args=parser.parse_args()
    routes={route.id:route for route in configured_routes()}
    if not args.confirm_free or args.route not in routes:
        raise SystemExit("Free account attestation and credentials are required. No API call made.")
    start=time.monotonic()
    checks=[]
    try:
        for case, text in zip(("english","hindi"),EXAMPLES):
            checks.append({"case":case,**check(routes[args.route],text,case)})
            if checks[-1]["result"]!="pass":
                break
    except RouteFailure as error:
        checks.append({"case":case,"step":getattr(error,"smoke_step","unknown"),
                       "call_seconds":getattr(error,"call_seconds",None),
                       "result":error.kind,"status":error.status,"retry_after":error.retry_after})
    passed=len(checks)==len(EXAMPLES) and all(item["result"]=="pass" for item in checks)
    print(json.dumps({"route":args.route,"smoke_passed":passed,"checks":checks,
                      "seconds":round(time.monotonic()-start,2)}))
    return 0 if passed else 1


if __name__=="__main__":
    raise SystemExit(main())
