# enos_pte

## Prijava v Android aplikacijo

Aplikacija prenese aktivne uporabnike prek `GET /api/users` in preveri PIN prek
`POST /api/auth/login` na nastavljenem naslovu strežnika. Prijava zahteva povezavo
s strežnikom. Uporabnike in PIN-e upravlja administrator v spletnem vmesniku;
PIN-i obstoječih uporabnikov se niso samodejno prenesli in jih mora administrator
najprej nastaviti. Stare lokalne prijave in PIN-i se ne uporabljajo več.
Za zaščito PIN-ov med prenosom naj strežnik uporablja HTTPS; pri naslovu HTTP
se PIN pošlje nešifrirano.