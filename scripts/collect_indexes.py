"""Bulk discovery from public government indexes. Outputs review candidates only."""
import hashlib
import json
import os
import platform
import re
import socket
import ssl
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from html.parser import HTMLParser
from pathlib import Path
from time import monotonic
from urllib.parse import urljoin, urlsplit
from urllib.error import HTTPError, URLError
from source_access import guarded_open as urlopen, require_access, check_robots, http_trace, now

from regional_indexes import RAJ, REGIONS, regional_rows
from district_portals import same_publisher, allowed_index_response
from national_budget import BUDGET, read_budget
from collect_bihar_dbt import SOURCE, LIMIT, collect
from bihar_source_policy import sources as bihar_sources, source_for_index
from bihar_sources import fetch_index as fetch_bihar_index, read_reviewed_export

CENTRAL = "https://www.dbtbharat.gov.in/central-scheme/list"
HORT = "https://horticulture.bihar.gov.in/SchemeDashboard.aspx"
PRIORITY = {SOURCE: "Bihar DBT", CENTRAL: "DBT Bharat", HORT: "Bihar Horticulture"}


KERALA = "https://sjd.kerala.gov.in/schemes.php"
MUZAFFARPUR = "https://muzaffarpur.nic.in/schemes/"
MSME = "https://my.msme.gov.in/mymsme/Scheme.aspx"
DISTRICTS = {
    MUZAFFARPUR: "Muzaffarpur, Bihar",
    "https://nalanda.nic.in/schemes/": "Nalanda, Bihar",
    "https://lucknow.nic.in/schemes/": "Lucknow, Uttar Pradesh",
    "https://bhopal.nic.in/en/schemes/": "Bhopal, Madhya Pradesh",
    "https://mysore.nic.in/en/schemes/": "Mysuru, Karnataka",
    "https://pune.gov.in/schemes/": "Pune, Maharashtra",
    "https://nashik.gov.in/schemes/": "Nashik, Maharashtra",
    "https://nagpur.gov.in/schemes/": "Nagpur, Maharashtra",
    "https://kolhapur.gov.in/schemes/": "Kolhapur, Maharashtra",
    "https://banka.nic.in/schemes/": "Banka, Bihar",
    "https://saran.nic.in/schemes/": "Saran, Bihar",
    "https://katihar.nic.in/schemes/": "Katihar, Bihar",
    "https://supaul.nic.in/schemes/": "Supaul, Bihar",
    "https://vaishali.nic.in/schemes/": "Vaishali, Bihar",
    "https://madhubani.nic.in/schemes/": "Madhubani, Bihar",
    "https://darbhanga.nic.in/schemes/": "Darbhanga, Bihar",
    "https://sitamarhi.nic.in/schemes/": "Sitamarhi, Bihar",
    "https://kishanganj.nic.in/schemes/": "Kishanganj, Bihar",
    "https://jehanabad.nic.in/en/schemes/": "Jehanabad, Bihar",
    "https://seraikela.nic.in/schemes/": "Seraikela Kharsawan, Jharkhand",
    "https://hazaribag.nic.in/schemes/": "Hazaribag, Jharkhand",
    "https://sahibganj.nic.in/schemes/": "Sahibganj, Jharkhand",
    "https://ramgarh.nic.in/schemes/": "Ramgarh, Jharkhand",
    "https://giridih.nic.in/schemes/": "Giridih, Jharkhand",
    "https://deoghar.nic.in/schemes/": "Deoghar, Jharkhand",
    "https://dhanbad.nic.in/schemes/": "Dhanbad, Jharkhand",
    "https://simdega.nic.in/en/schemes/": "Simdega, Jharkhand",
    "https://garhwa.nic.in/schemes/": "Garhwa, Jharkhand",
    "https://tawang.nic.in/schemes/": "Tawang, Arunachal Pradesh",
    "https://bagpat.nic.in/schemes/": "Baghpat, Uttar Pradesh",
    "https://gorakhpur.nic.in/schemes/": "Gorakhpur, Uttar Pradesh",
    "https://ferozepur.nic.in/schemes/": "Ferozepur, Punjab",
    "https://pathankot.nic.in/schemes/": "Pathankot, Punjab",
    "https://anand.nic.in/schemes/": "Anand, Gujarat",
    "https://bharuch.nic.in/schemes/": "Bharuch, Gujarat",
    "https://botad.nic.in/schemes/": "Botad, Gujarat",
    "https://baramulla.nic.in/schemes/": "Baramulla, Jammu and Kashmir",
    "https://doda.nic.in/schemes/": "Doda, Jammu and Kashmir",
    "https://sindhudurg.nic.in/en/schemes/": "Sindhudurg, Maharashtra",
    "https://pandhurna.nic.in/en/schemes/": "Pandhurna, Madhya Pradesh",
    "https://niuland.nic.in/schemes/": "Niuland, Nagaland",
    "https://coimbatore.nic.in/schemes/": "Coimbatore, Tamil Nadu",
    "https://tiruchirappalli.nic.in/schemes/": "Tiruchirappalli, Tamil Nadu",
    "https://krishnagiri.nic.in/schemes/": "Krishnagiri, Tamil Nadu",
    "https://chengalpattu.nic.in/schemes/": "Chengalpattu, Tamil Nadu",
    "https://vellore.nic.in/schemes/": "Vellore, Tamil Nadu",
    "https://kancheepuram.nic.in/schemes/": "Kancheepuram, Tamil Nadu",
    "https://ariyalur.nic.in/schemes/": "Ariyalur, Tamil Nadu",
    "https://cuddalore.nic.in/schemes/": "Cuddalore, Tamil Nadu",
    "https://karur.nic.in/schemes/": "Karur, Tamil Nadu",
    "https://tiruvallur.nic.in/schemes/": "Tiruvallur, Tamil Nadu",
    "https://chitradurga.nic.in/en/schemes/": "Chitradurga, Karnataka",
    "https://dk.nic.in/en/schemes/": "Dakshina Kannada, Karnataka",
    "https://chikkaballapur.nic.in/en/schemes/": "Chikkaballapur, Karnataka",
    "https://bengaluruurban.nic.in/en/schemes/": "Bengaluru Urban, Karnataka",
    "https://yadgir.nic.in/en/schemes/": "Yadgir, Karnataka",
    "https://davanagere.nic.in/en/schemes/": "Davanagere, Karnataka",
    "https://gadag.nic.in/en/schemes/": "Gadag, Karnataka",
    "https://shimoga.nic.in/en/schemes/": "Shivamogga, Karnataka",
    "https://vijayanagara.nic.in/en/schemes/": "Vijayanagara, Karnataka",
    "https://trivandrum.nic.in/en/schemes/": "Thiruvananthapuram, Kerala",
    "https://kollam.nic.in/en/schemes/": "Kollam, Kerala",
    "https://kottayam.nic.in/en/schemes/": "Kottayam, Kerala",
    "https://kozhikode.nic.in/en/schemes/": "Kozhikode, Kerala",
    "https://idukki.nic.in/en/schemes/": "Idukki, Kerala",
    "https://alappuzha.nic.in/en/schemes/": "Alappuzha, Kerala",
    "https://jashpur.nic.in/en/schemes/": "Jashpur, Chhattisgarh",
    "https://pauri.nic.in/schemes/": "Pauri Garhwal, Uttarakhand",
    "https://uttarkashi.nic.in/schemes/": "Uttarkashi, Uttarakhand",
    "https://tehri.nic.in/schemes/": "Tehri Garhwal, Uttarakhand",
    "https://ddinajpur.nic.in/schemes/": "Dakshin Dinajpur, West Bengal",
    "https://paschimmedinipur.gov.in/schemes/": "Paschim Medinipur, West Bengal",
    "https://bankura.gov.in/schemes/": "Bankura, West Bengal",
    "https://howrah.gov.in/schemes/": "Howrah, West Bengal",
    "https://paschimbardhaman.gov.in/schemes/": "Paschim Bardhaman, West Bengal",
    "https://birbhum.gov.in/schemes/": "Birbhum, West Bengal",
    "https://murshidabad.gov.in/schemes/": "Murshidabad, West Bengal",
    "https://s24pgs.gov.in/schemes/": "South 24 Parganas, West Bengal",
    "https://coochbehar.gov.in/schemes/": "Cooch Behar, West Bengal",
    "https://nadia.gov.in/schemes/": "Nadia, West Bengal",
    "https://darjeeling.gov.in/schemes/": "Darjeeling, West Bengal",
    "https://purbamedinipur.gov.in/schemes/": "Purba Medinipur, West Bengal",
    "https://north24parganas.gov.in/schemes/": "North 24 Parganas, West Bengal",
    "https://hplahaulspiti.nic.in/schemes/": "Lahaul and Spiti, Himachal Pradesh",
    "https://hpshimla.nic.in/schemes/": "Shimla, Himachal Pradesh",
    "https://hpkangra.nic.in/schemes/": "Kangra, Himachal Pradesh",
    "https://hpsolan.nic.in/schemes/": "Solan, Himachal Pradesh",
    "https://hpbilaspur.nic.in/schemes/": "Bilaspur, Himachal Pradesh",
    "https://hpchamba.nic.in/schemes/": "Chamba, Himachal Pradesh",
    "https://ukhrul.nic.in/schemes/": "Ukhrul, Manipur",
    "https://churachandpur.nic.in/schemes/": "Churachandpur, Manipur",
    "https://thoubal.nic.in/schemes/": "Thoubal, Manipur",
    "https://tamenglong.nic.in/schemes/": "Tamenglong, Manipur",
    "https://siaha.nic.in/schemes/": "Siaha, Mizoram",
    "https://aizawl.nic.in/schemes/": "Aizawl, Mizoram",
    "https://mamit.nic.in/schemes/": "Mamit, Mizoram",
    "https://lawngtlai.nic.in/schemes/": "Lawngtlai, Mizoram",
    "https://champhai.nic.in/schemes/": "Champhai, Mizoram",
    "https://serchhip.nic.in/schemes/": "Serchhip, Mizoram",
    "https://khowai.nic.in/schemes/": "Khowai, Tripura",
    "https://westtripura.nic.in/schemes/": "West Tripura, Tripura",
    "https://southtripura.nic.in/schemes/": "South Tripura, Tripura",
    "https://kargil.nic.in/schemes/": "Kargil, Ladakh",
    "https://khargone.nic.in/en/schemes/": "Khargone, Madhya Pradesh",
    "https://dhar.nic.in/en/schemes/": "Dhar, Madhya Pradesh",
    "https://mandla.nic.in/en/schemes/": "Mandla, Madhya Pradesh",
    "https://ujjain.nic.in/en/schemes/": "Ujjain, Madhya Pradesh",
    "https://satna.nic.in/en/schemes/": "Satna, Madhya Pradesh",
    "https://mandsaur.nic.in/en/schemes/": "Mandsaur, Madhya Pradesh",
    "https://ratlam.nic.in/en/schemes/": "Ratlam, Madhya Pradesh",
    "https://narmadapuram.nic.in/en/schemes/": "Narmadapuram, Madhya Pradesh",
    "https://agarmalwa.nic.in/en/schemes/": "Agar Malwa, Madhya Pradesh",
    "https://morena.nic.in/en/schemes/": "Morena, Madhya Pradesh",
    "https://shajapur.nic.in/en/schemes/": "Shajapur, Madhya Pradesh",
    "https://balaghat.nic.in/en/schemes/": "Balaghat, Madhya Pradesh",
    "https://mon.nic.in/schemes/": "Mon, Nagaland",
    "https://chumoukedima.nic.in/schemes/": "Chumoukedima, Nagaland",
    "https://zunheboto.nic.in/en/schemes/": "Zunheboto, Nagaland",
    "https://tuensang.nic.in/schemes/": "Tuensang, Nagaland",
    "https://dimapur.nic.in/schemes/": "Dimapur, Nagaland",
    "https://kiphire.nic.in/schemes/": "Kiphire, Nagaland",
    "https://noklak.nic.in/schemes/": "Noklak, Nagaland",
    "https://tseminyu.nic.in/schemes/": "Tseminyu, Nagaland",
    "https://longleng.nic.in/schemes/": "Longleng, Nagaland",
    "https://phek.nic.in/schemes/": "Phek, Nagaland",
    "https://peren-district.nic.in/schemes/": "Peren, Nagaland",
    "https://shamator.nic.in/schemes/": "Shamator, Nagaland",
    "https://southgoa.nic.in/schemes/": "South Goa, Goa",
    "https://kothagudem.telangana.gov.in/schemes/": "Bhadradri Kothagudem, Telangana",
    "https://adilabad.telangana.gov.in/schemes/": "Adilabad, Telangana",
    "https://hyderabad.telangana.gov.in/schemes/": "Hyderabad, Telangana",
    "https://wanaparthy.telangana.gov.in/schemes/": "Wanaparthy, Telangana",
    "https://mahabubabad.telangana.gov.in/schemes/": "Mahabubabad, Telangana",
    "https://warangal.telangana.gov.in/schemes/": "Warangal, Telangana",
    "https://rangareddy.telangana.gov.in/schemes/": "Ranga Reddy, Telangana",
    "https://peddapalli.telangana.gov.in/schemes/": "Peddapalli, Telangana",
    "https://nalgonda.telangana.gov.in/schemes/": "Nalgonda, Telangana",
    "https://asifabad.telangana.gov.in/schemes/": "Kumuram Bheem Asifabad, Telangana",
    "https://hanumakonda.telangana.gov.in/schemes/": "Hanumakonda, Telangana",
    "https://karimnagar.telangana.gov.in/schemes/": "Karimnagar, Telangana",
    "https://visakhapatnam.ap.gov.in/schemes/": "Visakhapatnam, Andhra Pradesh",
    "https://eluru.ap.gov.in/schemes/": "Eluru, Andhra Pradesh",
    "https://prakasam.ap.gov.in/schemes/": "Prakasam, Andhra Pradesh",
    "https://nandyal.ap.gov.in/schemes/": "Nandyal, Andhra Pradesh",
    "https://westgodavari.ap.gov.in/schemes/": "West Godavari, Andhra Pradesh",
    "https://eastjaintiahills.gov.in/schemes/": "East Jaintia Hills, Meghalaya",
    "https://southgarohills.gov.in/schemes/": "South Garo Hills, Meghalaya",
    "https://northgarohills.gov.in/schemes/": "North Garo Hills, Meghalaya",
    "https://kapurthala.gov.in/schemes/": "Kapurthala, Punjab",
    "https://jind.gov.in/schemes/": "Jind, Haryana",
    "https://gurugram.gov.in/schemes/": "Gurugram, Haryana",
    "https://palghar.gov.in/en/schemes/": "Palghar, Maharashtra",
    "https://ratnagiri.gov.in/en/schemes/": "Ratnagiri, Maharashtra",
    "https://mumbaisuburban.gov.in/en/schemes/": "Mumbai Suburban, Maharashtra",
    "https://www.satara.gov.in/en/schemes/": "Satara, Maharashtra",
    "https://nanded.gov.in/en/schemes/": "Nanded, Maharashtra",
    "https://chhatrapatisambhajinagar.maharashtra.gov.in/en/schemes/": "Chhatrapati Sambhajinagar, Maharashtra",
    "https://akola.gov.in/en/schemes/": "Akola, Maharashtra",
    "https://buldhana.nic.in/en/schemes/": "Buldhana, Maharashtra",
    "https://thane.nic.in/en/schemes/": "Thane, Maharashtra",
    "https://chanda.nic.in/en/schemes/": "Chandrapur, Maharashtra",
    "https://bilaspur.gov.in/en/schemes/": "Bilaspur, Chhattisgarh",
    "https://kawardha.gov.in/en/schemes/": "Kabirdham, Chhattisgarh",
    "https://gaurela-pendra-marwahi.cg.gov.in/schemes/": "Gaurela-Pendra-Marwahi, Chhattisgarh",
    "https://kanker.gov.in/en/schemes/": "Kanker, Chhattisgarh",
    "https://durg.gov.in/en/schemes/": "Durg, Chhattisgarh",
    "https://mungeli.gov.in/en/schemes/": "Mungeli, Chhattisgarh",
    "https://bijapur.gov.in/en/schemes/": "Bijapur, Chhattisgarh",
    "https://manendragarh-chirmiri-bharatpur.cg.gov.in/en/schemes/": "Manendragarh-Chirmiri-Bharatpur, Chhattisgarh",
    "https://balrampur.gov.in/en/schemes/": "Balrampur Ramanujganj, Chhattisgarh",
    "https://sarangarh-bilaigarh.cg.gov.in/en/schemes/": "Sarangarh-Bilaigarh, Chhattisgarh",
    "https://dmnorth.delhi.gov.in/schemes/": "North Delhi, Delhi",
    "https://dmsouth.delhi.gov.in/schemes/": "South Delhi, Delhi",
    "https://dmnorthwest.delhi.gov.in/schemes/": "North West Delhi, Delhi",
    "https://dmsouthwest.delhi.gov.in/schemes/": "South West Delhi, Delhi",
    "https://dmnewdelhi.delhi.gov.in/schemes/": "New Delhi, Delhi",
    "https://dmcentralnorth.delhi.gov.in/schemes/": "Central North Delhi, Delhi",
    "https://dmnortheast.delhi.gov.in/schemes/": "North East Delhi, Delhi",
    "https://dmouternorth.delhi.gov.in/schemes/": "Outer North Delhi, Delhi",
    "https://dmeast.delhi.gov.in/schemes/": "East Delhi, Delhi",
    "https://wayanad.gov.in/en/schemes/": "Wayanad, Kerala",
    "https://sitapur.nic.in/schemes/": "Sitapur, Uttar Pradesh",
    "https://aligarh.nic.in/schemes/": "Aligarh, Uttar Pradesh",
    "https://shravasti.nic.in/schemes/": "Shravasti, Uttar Pradesh",
    "https://balrampur.nic.in/schemes/": "Balrampur, Uttar Pradesh",
    "https://bhadohi.nic.in/schemes/": "Bhadohi, Uttar Pradesh",
    "https://saharanpur.nic.in/schemes/": "Saharanpur, Uttar Pradesh",
    "https://basti.nic.in/schemes/": "Basti, Uttar Pradesh",
    "https://lalitpur.nic.in/en/schemes/": "Lalitpur, Uttar Pradesh",
    "https://jalaun.nic.in/schemes/": "Jalaun, Uttar Pradesh",
    "https://sivaganga.nic.in/schemes/": "Sivaganga, Tamil Nadu",
    "https://bangalorerural.nic.in/en/schemes/": "Bengaluru Rural, Karnataka",
    "https://sheohar.nic.in/schemes/": "Sheohar, Bihar",
    "https://dumka.nic.in/schemes/": "Dumka, Jharkhand",
    "https://khunti.nic.in/schemes/": "Khunti, Jharkhand",
    "https://jammu.nic.in/schemes/": "Jammu, Jammu and Kashmir",
    "https://bandipore.nic.in/schemes/": "Bandipora, Jammu and Kashmir",
    "https://srinagar.nic.in/schemes/": "Srinagar, Jammu and Kashmir",
    "https://reasi.nic.in/schemes/": "Reasi, Jammu and Kashmir",
    "https://kupwara.nic.in/schemes/": "Kupwara, Jammu and Kashmir",
    "https://ganderbal.nic.in/schemes/": "Ganderbal, Jammu and Kashmir",
    "https://budgam.nic.in/schemes/": "Budgam, Jammu and Kashmir",
    "https://roing.nic.in/schemes/": "Lower Dibang Valley, Arunachal Pradesh",
    "https://papumpare.nic.in/schemes/": "Papum Pare, Arunachal Pradesh",
    "https://siang.nic.in/schemes/": "Siang, Arunachal Pradesh",
    "https://westsiang.nic.in/schemes/": "West Siang, Arunachal Pradesh",
    "https://eastkameng.nic.in/schemes/": "East Kameng, Arunachal Pradesh",
    "https://eastsiang.nic.in/schemes/": "East Siang, Arunachal Pradesh",
    "https://kradaadi.nic.in/schemes/": "Kra Daadi, Arunachal Pradesh",
    "https://namsai.nic.in/schemes/": "Namsai, Arunachal Pradesh",
    "https://shiyomi.nic.in/schemes/": "Shi Yomi, Arunachal Pradesh",
    "https://kurungkumey.nic.in/schemes/": "Kurung Kumey, Arunachal Pradesh",
    "https://lohit.nic.in/schemes/": "Lohit, Arunachal Pradesh",
    "https://soreng.nic.in/schemes/": "Soreng, Sikkim",
    "https://pakyongdistrict.nic.in/schemes/": "Pakyong, Sikkim",
    "https://mangan.nic.in/schemes/": "Mangan, Sikkim",
    "https://gyalshing.nic.in/schemes/": "Gyalshing, Sikkim",
    "https://nicobars.andaman.nic.in/schemes/": "Nicobars, Andaman and Nicobar Islands",
    "https://northmiddle.andaman.nic.in/schemes/": "North and Middle Andaman, Andaman and Nicobar Islands",
    "https://southandaman.nic.in/schemes/": "South Andaman, Andaman and Nicobar Islands",
    "https://dnh.gov.in/schemes/": "Dadra and Nagar Haveli, Dadra and Nagar Haveli and Daman and Diu",
    "https://jangaon.telangana.gov.in/schemes/": "Jangaon, Telangana",
    "https://kamareddy.telangana.gov.in/schemes/": "Kamareddy, Telangana",
    "https://mahabubnagar.telangana.gov.in/schemes/": "Mahabubnagar, Telangana",
    "https://dharashiv.maharashtra.gov.in/schemes/": "Dharashiv, Maharashtra",
    "https://gadchiroli.gov.in/schemes/": "Gadchiroli, Maharashtra",
    "https://hingoli.nic.in/en/schemes/": "Hingoli, Maharashtra",
    "https://mohla-manpur-ambagarhchowki.cg.gov.in/en/schemes/": "Mohla Manpur Ambagarh Chowki, Chhattisgarh",
    "https://surajpur.nic.in/en/schemes/": "Surajpur, Chhattisgarh",
    "https://palakkad.nic.in/en/schemes/": "Palakkad, Kerala",
    "https://sultanpur.nic.in/schemes/": "Sultanpur, Uttar Pradesh",
    "https://firozabad.nic.in/schemes/": "Firozabad, Uttar Pradesh",
    "https://ghaziabad.nic.in/en/schemes/": "Ghaziabad, Uttar Pradesh",
    "https://bulandshahar.nic.in/schemes/": "Bulandshahr, Uttar Pradesh",
    "https://indore.nic.in/en/schemes/": "Indore, Madhya Pradesh",
    "https://jabalpur.nic.in/en/schemes/": "Jabalpur, Madhya Pradesh",
    "https://khandwa.nic.in/en/schemes/": "Khandwa, Madhya Pradesh",
    "https://bhind.nic.in/en/schemes/": "Bhind, Madhya Pradesh",
    "https://umaria.mp.gov.in/schemes/": "Umaria, Madhya Pradesh",
    "https://burhanpur.nic.in/en/schemes/": "Burhanpur, Madhya Pradesh",
    "https://jhabua.nic.in/en/schemes/": "Jhabua, Madhya Pradesh",
    "https://rewa.nic.in/en/schemes/": "Rewa, Madhya Pradesh",
    "https://datia.nic.in/en/schemes/": "Datia, Madhya Pradesh",
    "https://aurangabad.bih.nic.in/schemes/": "Aurangabad, Bihar",
    "https://bhagalpur.nic.in/schemes/": "Bhagalpur, Bihar",
    "https://eastchamparan.nic.in/schemes/": "East Champaran, Bihar",
    "https://siwan.nic.in/schemes/": "Siwan, Bihar",
    "https://gopalganj.nic.in/schemes/": "Gopalganj, Bihar",
    "https://yanam.gov.in/schemes/": "Yanam, Puducherry",
    "https://karaikal.gov.in/schemes/": "Karaikal, Puducherry",
    "https://puducherry-dt.gov.in/schemes/": "Puducherry, Puducherry",
    "https://nagapattinam.nic.in/schemes/": "Nagapattinam, Tamil Nadu",
    "https://madurai.nic.in/schemes/": "Madurai, Tamil Nadu",
    "https://tenkasi.nic.in/schemes/": "Tenkasi, Tamil Nadu",
    "https://mandya.nic.in/en/schemes/": "Mandya, Karnataka",
    "https://surat.nic.in/schemes/": "Surat, Gujarat",
    "https://dahod.nic.in/schemes/": "Dahod, Gujarat",
    "https://kachchh.nic.in/schemes/": "Kachchh, Gujarat",
    "https://rajkot.nic.in/schemes/": "Rajkot, Gujarat",
    "https://kheda.nic.in/schemes/": "Kheda, Gujarat",
    "https://jhajjar.nic.in/schemes/": "Jhajjar, Haryana",
    "https://pakur.nic.in/schemes/": "Pakur, Jharkhand",
    "https://fatehgarhsahib.nic.in/schemes/": "Fatehgarh Sahib, Punjab",
    "https://ludhiana.nic.in/schemes/": "Ludhiana, Punjab",
    "https://bathinda.nic.in/schemes/": "Bathinda, Punjab",
    "https://sasnagar.nic.in/schemes/": "SAS Nagar, Punjab",
    "https://hoshiarpur.nic.in/schemes/": "Hoshiarpur, Punjab",
    "https://fazilka.nic.in/schemes/": "Fazilka, Punjab",
    "https://malerkotla.nic.in/schemes/": "Malerkotla, Punjab",
    "https://chandigarhdistrict.nic.in/schemes/": "Chandigarh, Chandigarh",
    "https://nainital.nic.in/schemes/": "Nainital, Uttarakhand",
    "https://pithoragarh.nic.in/schemes/": "Pithoragarh, Uttarakhand",
    "https://almora.nic.in/schemes/": "Almora, Uttarakhand",
    "https://haridwar.nic.in/schemes/": "Haridwar, Uttarakhand",
    "https://guntur.nic.in/schemes/": "Guntur, Andhra Pradesh",
    "https://tengnoupal.nic.in/schemes/": "Tengnoupal, Manipur",
    "https://imphaleast.nic.in/schemes/": "Imphal East, Manipur",
    "https://mokokchung.nic.in/schemes/": "Mokokchung, Nagaland",
    "https://kohima.nic.in/schemes/": "Kohima, Nagaland",
    "https://uppersubansiri.nic.in/schemes/": "Upper Subansiri, Arunachal Pradesh",
    "https://anjaw.nic.in/schemes/": "Anjaw, Arunachal Pradesh",
    "https://kolasib.nic.in/schemes/": "Kolasib, Mizoram",
    "https://leh.nic.in/schemes/": "Leh, Ladakh",
    "https://namchi.nic.in/schemes/": "Namchi, Sikkim",
}
CENTRAL_ALT = "https://dbtbharat.gov.in/central-scheme/list"


class Index(HTMLParser):
    def __init__(self, url, base_url=None):
        super().__init__()
        self.url = url
        self.base_url = base_url or url
        self.in_main = False
        self.main_h1 = None
        self.scheme_heading = False
        self.in_paragraph = False
        self.explicit_empty = False
        self.department = ""
        self.last = ""
        self.anchor = None
        self.items = {}
        self.pages = set()
        self.heading = None
        self.anchor_text = []
        self.li = None
        self.ignore = False
        self.cells = []
        self.cell = None
        self.guideline = ""

    def add(self, name, link):
        name = " ".join(name.split())
        if not name or len(name) > 450:
            return
        target = urljoin(self.base_url, link)
        if urlsplit(target).scheme != "https" or link.startswith("#"):
            target = self.url
        if self.url == KERALA or self.url in DISTRICTS:
            parsed = urlsplit(target)
            if not same_publisher(self.url, target):
                return
            if self.url == KERALA:
                if parsed.path != "/scheme-info.php" or "scheme_id=" not in parsed.query:
                    return
            elif not parsed.path.startswith(("/scheme/", "/en/scheme/")):
                return
        key = "|".join([self.url, self.department, name.casefold()])
        if self.url == KERALA or self.url in DISTRICTS:
            key = target.split("#")[0]
        uid = hashlib.sha256(key.encode()).hexdigest()[:24]
        self.items[uid] = dict(source_id=uid, name=name, department=self.department,
                               listed_url=target, review_status="needs_review")

    def handle_starttag(self, tag, attrs):
        if self.url in DISTRICTS:
            if tag == "main":
                self.in_main = True
            elif self.in_main and tag == "h1":
                self.main_h1 = []
            elif self.in_main and tag == "p":
                self.in_paragraph = True
        if tag in ("script", "style"):
            self.ignore = True
        if self.url == MSME:
            if tag == "tr":
                self.cells, self.guideline = [], ""
            if tag == "td":
                self.cell = []
            if tag == "a" and self.cell is not None:
                self.guideline = dict(attrs).get("href") or ""
            return
        if tag == "li":
            self.li = []
            self.link = ""
        if tag == "h2":
            self.heading = []
        if tag == "a":
            self.anchor_text = []
            self.anchor = (dict(attrs).get("href") or "").strip()
            if self.li is not None:
                self.link = self.anchor

    def handle_data(self, data):
        s = " ".join(data.split())
        if self.ignore or not s:
            return
        if self.url == MSME:
            if self.cell is not None:
                self.cell.append(s)
            return
        if self.url == KERALA or self.url in DISTRICTS:
            if self.main_h1 is not None:
                self.main_h1.append(s)
            if (self.in_main and self.scheme_heading and self.in_paragraph
                    and s.casefold().rstrip(".") == "sorry, there is no scheme"):
                self.explicit_empty = True
            if self.heading is not None:
                self.heading.append(s)
            if self.anchor is not None:
                self.anchor_text.append(s)
            return
        if self.url == HORT:
            self.department = "Directorate of Horticulture, Bihar"
            if "आवेदन करें" in s:
                if self.last:
                    self.add(self.last, self.anchor or "")
                self.last = ""
            elif self.anchor is None and "विवरण" not in s and re.search("[अ-ह]", s):
                self.last = s
        elif self.li is not None:
            self.li.append(s)
        else:
            match = re.search(r"(.+?)\s*:\s*\d+\s+Schemes?", s, re.I)
            if match:
                self.department = match[1].strip()

    def handle_endtag(self, tag):
        if tag == "h1" and self.main_h1 is not None:
            self.scheme_heading = " ".join(self.main_h1).casefold() == "schemes"
            self.main_h1 = None
        elif tag == "p":
            self.in_paragraph = False
        elif tag == "main":
            self.in_main = False
        if tag in ("script", "style"):
            self.ignore = False
        if self.url == MSME:
            if tag == "td" and self.cell is not None:
                self.cells.append(" ".join(self.cell))
                self.cell = None
            if tag == "tr" and len(self.cells) >= 2:
                name = self.cells[-2]
                if name and name.lower() != "schemes" and (self.guideline or self.cells[-1].startswith("http")):
                    self.department = "Ministry of Micro, Small and Medium Enterprises"
                    self.add(name, self.guideline or self.cells[-1])
            return
        if tag == "h2" and self.heading is not None:
            self.last = " ".join(self.heading)
            self.heading = None
        if tag == "a":
            if self.url in DISTRICTS and self.anchor:
                page = urljoin(self.base_url, self.anchor)
                parsed_page = urlsplit(page)
                if (same_publisher(self.url, page) and not parsed_page.query and not parsed_page.fragment
                        and re.fullmatch(r"/(?:en/)?schemes/page/[1-9][0-9]?/", parsed_page.path)):
                    self.pages.add(page)
            label = " ".join(self.anchor_text)
            if self.url == KERALA and self.anchor:
                self.department = "Social Justice Department, Kerala"
                self.add(label, self.anchor)
            elif (self.url in DISTRICTS and self.anchor
                    and (label.casefold() == "view details"
                         or (self.in_main and self.scheme_heading
                             and label.casefold() in {"view all", "विवरण देखें"}))):
                self.department = DISTRICTS[self.url] + " (district listing)"
                self.add(self.last, self.anchor)
                self.last = ""
            self.anchor = None
        if tag == "li" and self.li is not None:
            if self.url == CENTRAL and self.department:
                self.add(" ".join(self.li), self.link)
            self.li = None


def fetch_page(url, endpoint):
    with urlopen(endpoint, timeout=55 if url == RAJ else 22) as response:
        allowed = (CENTRAL, CENTRAL_ALT) if url == CENTRAL else (url,)
        actual = response.url
        if url in DISTRICTS:
            valid_response = allowed_index_response(url, endpoint, actual)
        else:
            valid_response = actual in allowed
        if not valid_response:
            raise ValueError("Unexpected redirect")
        data = response.read(LIMIT + 1)
    if len(data) > LIMIT:
        raise ValueError("Source exceeds size limit")
    html = data.decode("utf-8-sig")
    if url == SOURCE:
        return collect(html), set()
    if url in REGIONS:
        return (regional_rows(url, html), None), set()
    parser = Index(url, actual)
    parser.feed(html)
    parser.close()
    if not parser.items and not (url in DISTRICTS and parser.explicit_empty):
        raise ValueError("No recognized scheme rows")
    return (list(parser.items.values()), None), parser.pages


def fetch(url, endpoint):
    if source_for_index(url):
        return fetch_bihar_index(url), None
    if url in BUDGET:
        return read_budget(url)
    deadline = monotonic() + 35
    (rows, skipped), pages = fetch_page(url, endpoint)
    found = {row["source_id"]: row for row in rows}
    visited = {endpoint}
    while pages - visited:
        if len(visited) >= 10 or monotonic() >= deadline:
            print(f"::warning::Partial pagination for {url}")
            break
        page = min(pages - visited)
        visited.add(page)
        try:
            (extra, _), links = fetch_page(url, page)
        except (OSError, ValueError, EOFError):
            print(f"::warning::Incomplete directory {url}")
            break
        pages.update(links)
        found.update((row["source_id"], row) for row in extra)
    return list(found.values()), skipped


def classify_failure(exc):
    """Map source fetch failures to stable, reviewable categories."""
    if isinstance(exc, PermissionError):
        return "policy_blocked"
    if isinstance(exc, (TimeoutError, socket.timeout)):
        return "timeout"
    if isinstance(exc, ssl.SSLError):
        return "tls_error"
    if isinstance(exc, HTTPError):
        return "rate_limited" if exc.code == 429 else "unavailable"
    if isinstance(exc, URLError):
        return classify_failure(exc.reason)
    if isinstance(exc, UnicodeDecodeError):
        return "parsing_failure"
    if isinstance(exc, ValueError):
        message = str(exc).casefold()
        if "no recognized" in message or "no dbt records" in message or "no benefit titles" in message:
            return "changed_html"
        if "unexpected redirect" in message:
            return "unavailable"
        return "parsing_failure"
    if isinstance(exc, EOFError):
        return "unavailable"
    if isinstance(exc, OSError):
        return "unavailable"
    return "unknown"


def collect_source(url):
    report = dict(source=url, collected_at=now(), python_version=platform.python_version(),
                  attempts=[], count=0)
    endpoints = (CENTRAL_ALT, CENTRAL) if url == CENTRAL else (url,)
    if url == RAJ:
        endpoints = (url, url)
    errors = []
    caught = []
    for endpoint in endpoints:
        attempt = dict(requested_url=endpoint, started_at=now(), http_requests=[],
                       index_fetch_attempted=False, http_status=None)
        report["attempts"].append(attempt)
        token = http_trace.set(attempt["http_requests"])
        try:
            require_access(endpoint)
            if url in PRIORITY:
                check_robots(endpoint)
            attempt["index_fetch_attempted"] = True
            rows, skipped = fetch(url, endpoint)
            report.update(candidates=rows, count=len(rows), skipped_rows=skipped,
                          requested_url=endpoint)
            if not rows:
                report["source_status"] = "explicit_empty_index"
            print(endpoint, len(rows), "candidates", report.get("source_status", ""))
            return report
        except (OSError, ValueError, EOFError) as exc:
            category = classify_failure(exc)
            caught.append(category)
            errors.append(f"{category}: {type(exc).__name__} {exc}")
            attempt.update(failure_type=category, exception=type(exc).__name__, error=str(exc))
            if isinstance(exc, HTTPError):
                attempt["http_status"] = exc.code
            if category == "policy_blocked":
                break
        finally:
            requests = attempt["http_requests"]
            if attempt["index_fetch_attempted"]:
                index_requests = [r for r in requests if r["requested_url"] == endpoint]
                if index_requests:
                    attempt["http_status"] = index_requests[-1]["http_status"]
            attempt["finished_at"] = now()
            http_trace.reset(token)
    source = source_for_index(url)
    if source:
        try:
            rows = read_reviewed_export(source)
            report.update(candidates=rows, count=len(rows), skipped_rows=None,
                          input_mode="reviewed_official_export", fetch_errors=errors)
            return report
        except (OSError, ValueError, TypeError) as exc:
            errors.append(f"export: {type(exc).__name__} {exc}")
    report.update(error=" | ".join(errors), failure_types=sorted(set(caught)),
                  source_status="policy_blocked" if "policy_blocked" in caught else "fetch_failed")
    print("::warning::" + escape_warning(f"Unavailable {url} - {report['error']}"))
    return report


def escape_warning(message):
    return message.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")


def priority_summary(reports):
    """Use this run's counts only, never retained public-feed listings."""
    by_source = {r["source"]: r for r in reports}
    lines = ["### Priority source results (fresh fetch only)", "",
             "| Source | Fresh listings | Result |", "|---|---:|---|"]
    for url, name in PRIORITY.items():
        report = by_source.get(url, {})
        count = report.get("count", 0)
        status = report.get("source_status", "fetched" if report else "missing_report")
        result = f"WARNING: {status}" if not count else status
        lines.append(f"| {name} | {count} | {result} |")
        if not count:
            print("::warning::" + escape_warning(f"{name}: zero fresh listings ({status})"))
    return "\n".join(lines) + "\n"



def main():
    with ThreadPoolExecutor(max_workers=5) as pool:
        reports = list(pool.map(collect_source, (CENTRAL, HORT, SOURCE, *(s["index_url"] for s in bihar_sources()), KERALA, MSME, *DISTRICTS, *REGIONS, *BUDGET)))
    Path("scheme-review.json").write_text(
        json.dumps(reports, ensure_ascii=False, indent=2), encoding="utf-8")
    summary = priority_summary(reports)
    print(summary)
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as out:
            out.write(summary)
    if not any(r["count"] for r in reports):
        raise SystemExit("All sources unavailable")


if __name__ == "__main__":
    main()
