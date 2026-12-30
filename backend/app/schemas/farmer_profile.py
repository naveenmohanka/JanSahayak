
from typing import Literal, Optional

from pydantic import BaseModel, Field


class FarmerProfile(BaseModel):
    """
    Farmer information used by the scheme eligibility engine.

    None means the information has not been provided or verified.
    It must not be treated as False.
    """

    # General location information
    state: Optional[str] = None
    district: Optional[str] = None

    # PM-KISAN: basic eligibility
    family_has_cultivable_land: Optional[bool] = None

    # PM-KISAN: exclusion conditions
    family_is_institutional_landholder: Optional[bool] = None
    family_has_constitutional_post_holder: Optional[bool] = None
    family_has_excluded_elected_office_holder: Optional[bool] = None
    family_has_excluded_government_employee: Optional[bool] = None
    family_has_excluded_pensioner: Optional[bool] = None
    family_has_income_tax_payer: Optional[bool] = None
    family_has_practicing_registered_professional: Optional[bool] = None
    family_is_nri_new_beneficiary: Optional[bool] = None

    # PMFBY: crop and insurance information
    farmer_grows_notified_crop: Optional[bool] = None
    farm_is_in_notified_area: Optional[bool] = None
    farmer_has_insurable_interest: Optional[bool] = None

    # Additional information for PMFBY availability checks
    crop: Optional[str] = None
    season: Optional[Literal["kharif", "rabi", "other"]] = None
    crop_year: Optional[str] = None
    insurance_unit: Optional[str] = None

    # Farmer cultivation category
    cultivation_type: Optional[
        Literal["owner", "tenant", "sharecropper", "other"]
    ] = None
