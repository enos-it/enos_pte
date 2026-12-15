# ENOS PTE – navodila za uporabo

Aplikacija ENOS PTE je namenjena popisu števcev na lokacijah **Jesenice** in **Bela** ter vodenju dostav **sekancev** (tehtanje, vzorčenje, sušenje). Odčitki števcev se po pregledu pošljejo na strežnik, iz katerega se pripravlja dnevno poročilo.

Ob prvi uporabi se mora naprava povezati s strežnikom in prenesti šifrante. Dokler prenos ne uspe, uporaba aplikacije ni mogoča; na začetnem zaslonu je mogoče tudi nastaviti naslov strežnika. Po uspešnem prenosu aplikacija uporablja lokalno shranjene šifrante in jih ob zagonu poskuša osvežiti. Ročni prenos je na voljo v nastavitvah. Pred pošiljanjem odčitkov in dostav se šifranti ponovno prenesejo; če prenos ne uspe, podatki ostanejo na napravi.

Ta različica predvideva prazno lokalno shrambo ob prvem prehodu; obstoječih odčitkov in rutin ne preseli.

---

## Vsebina

1. [Prijava](#1-prijava)
2. [Glavni meni](#2-glavni-meni)
3. [Števci – vpis odčitkov](#3-števci--vpis-odčitkov)
4. [Pregled popisa in pošiljanje na strežnik](#4-pregled-popisa-in-pošiljanje-na-strežnik)
5. [Nastavitve – PIN in rutine](#5-nastavitve--pin-in-rutine)
6. [Sekanci](#6-sekanci)
7. [Obhod biomasne kotlovnice](#7-obhod-biomasne-kotlovnice)
8. [Administracija](#8-administracija)
9. [Pogoste težave](#9-pogoste-težave)

---

## 1. Prijava

1. Pod **Izberi uporabnika** izberi svoje ime.
2. Vnesi svoj **4-mestni PIN**. Ko vneseš četrto številko, se prijava izvede sama.
3. Če je PIN napačen, se izpiše **»Napačen PIN.«** – poskusi znova.

> Vsak uporabnik se prijavi s **svojim** imenom. Ime se zapiše pri vsakem odčitku in dostavi ter se pošlje na strežnik.

---

## 2. Glavni meni

Po prijavi se odpre glavni meni z izbiro:

| Gumb | Namen |
|---|---|
| **ŠTEVCI** | Vpis, pregled in pošiljanje odčitkov |
| **SEKANCI** | Dostave, vzorčenje, suho tehtanje in zgodovina |
| **OBHOD** | Obhod biomasne kotlovnice in zgodovina obhodov |
| **NASTAVITVE** | PIN, rutine števcev in vrstni red obhoda |

Spodaj je ime prijavljenega uporabnika in gumb **Odjava**. Ob koncu dela se vedno odjavi.

---

## 3. Števci – vpis odčitkov

### 3.1 Izbira lokacije in prikaza

Na vrhu zaslona **VPIS ŠTEVCEV**:

- izberi **lokacijo** (JESENICE ali BELA),
- pri **Prikaz** izberi:
  - **Vsi števci** – prikažejo se vsi števci izbrane lokacije, ali
  - eno od svojih **rutin** – prikažejo se samo števci iz rutine, v vrstnem redu, kot si ga nastavil (glej [5.2 Rutine](#52-rutine)).

Ko so danes vpisani vsi števci iz rutine, se prikaže **»✅ Današnja rutina … opravljena«**.

### 3.2 Vpis vrednosti

1. Pri **Števec** izberi števec. Ob imenu je napisana naprava in enota (npr. *BOSCH · Števec zagonov (h)*).
2. V polju **Vrednost** je že vpisana **zadnja vpisana vrednost** tega števca. Popravi jo na trenutno stanje.
3. Pazi na število decimalk – pod poljem piše, koliko jih je dovoljenih (npr. *Celo število* ali *Največ 1 decimalka (npr. 1234.5)*). Decimalno ločilo je lahko pika ali vejica.
4. Pritisni **Shrani**. Izpiše se **»Vnos shranjen«**.

Po shranjevanju aplikacija **sama preskoči na naslednji števec** (v rutini v nastavljenem vrstnem redu). Ko vpišeš zadnji števec rutine, se izpiše **»Rutina … opravljena!«**.

Če popis prekineš (greš nazaj v meni, zakleneš telefon, obrneš zaslon), se ob vrnitvi v **VPIS ŠTEVCEV** odpre **isti števec in lokacija**, kjer si ostal. To velja za isti dan – naslednji dan se popis začne na začetku rutine.

### 3.3 Opozorilo »Preveri vrednost«

Če je vpisana vrednost nenavadna, aplikacija pred shranjevanjem opozori:

- **števci, ki samo naraščajo** (ure, zagoni, plin, elektrika, toplota …): vrednost je **manjša** od zadnje ali pa je **porast nenavadno velik** glede na dosedanje porabe,
- **ostali števci** (temperature, tlaki, moč …): vrednost je precej nižja ali višja od zadnjih 10 odčitkov.

Možnosti:

- **Popravi** – vrneš se na vpis in vrednost popraviš.
- **SHRANI VSEENO** – vrednost se shrani (npr. če je bil števec zamenjan ali je naprava ustavljena). Ta odločitev se zabeleži v dnevnik.

### 3.4 Zadnji vnosi

Pod vpisom je seznam **Zadnji vnosi** s časom, števcem in vrednostjo – za hitro kontrolo, kaj je bilo pravkar vpisano.

---

## 4. Pregled popisa in pošiljanje na strežnik

Odčitki se **ne pošljejo samodejno**. Ko končaš popis (npr. ob koncu izmene):

1. Na zaslonu VPIS ŠTEVCEV pritisni **Pregled popisa (N)**. Število N pove, koliko tvojih odčitkov še ni poslanih.
2. Na zaslonu **Pregled popisa** sta zavihka **JESENICE** in **BELA**. Odčitki so razvrščeni po skupinah (SPTE, KOTLI, GLAVNI, VODARNA …), prikazana sta števec in vrednost.
3. Preglej vrednosti. Za popravek **tapni odčitek**:
   - vpiši pravilno vrednost in pritisni **Shrani**, ali
   - pritisni **Izbriši** in potrdi – odčitek se izbriše in se ne pošlje.
4. Pritisni **Pošlji (N)** – gumb je desno zgoraj, ob naslovu.

Pomembno:

- Pošljejo se **vsi tvoji neposlani odčitki z obeh lokacij** – zavihka sta samo za pregled.
- Vidiš in pošiljaš **samo svoje** odčitke. Odčitke drugega uporabnika pošlje on sam.
- Skupaj z vrednostjo se pošljeta tudi **ime uporabnika** in **čas vpisa**.
- Če se odčitek popravi po pošiljanju, se pošlje znova.
- Ko je vse poslano, gumb kaže **»Vsi odčitki so poslani«**.

Pošiljanje deluje samo, ko je naprava v **službenem omrežju**. Če ni, se izpiše *»Strežnik ni dosegljiv. Ali je naprava v službenem omrežju?«* – odčitki ostanejo shranjeni in jih pošlješ kasneje.

---

## 5. Nastavitve – PIN in rutine

Nastavitve odpreš v glavnem meniju (**NASTAVITVE**).

### 5.1 Sprememba PIN-a

1. Pritisni **Spremeni PIN**.
2. Vnesi nov **4-mestni PIN** in shrani.

### 5.2 Rutine

Rutina je tvoj seznam števcev v vrstnem redu, po katerem hodiš pri popisu. Pri vpisu potem aplikacija sama skače od števca do števca.

**Nova rutina**

1. V razdelku **Rutine** pritisni **+ Dodaj** in vpiši ime rutine (npr. *Jutranji obhod Bela*).
2. Pri rutini pritisni **Uredi**.
3. Spodaj (**2) Dodaj/odstrani števce**) izberi lokacijo in označi števce. Pomagaš si z iskanjem (**Išči števec**) ter gumboma **Izberi vse** / **Odstrani vse** pri skupini. Med iskanjem se zgornji seznam rutine skrči, da iskalnik ostane nad tipkovnico.
4. Zgoraj (**1) Rutina – vrstni red števcev pri vpisu**) uredi vrstni red s puščicama gor/dol.
5. Pritisni **Shrani**.

**Uporaba rutine**

- Pri rutini pritisni **Nastavi** – postane aktivna (*… števcev • aktivna*), ali
- rutino izberi neposredno na zaslonu VPIS ŠTEVCEV pri **Prikaz**.

Rutino izbrišeš z **Briši**.

> Nov števec v aplikaciji (npr. elektrika SPTE Bela) se v obstoječe rutine **ne doda sam** – dodaj ga z **Uredi**.

---

## 6. Sekanci

Na zaslonu **SEKANCI** so **Aktivne dostave** (še niso zaključene) in gumb **ZGODOVINA DOSTAV** za zaključene dostave.

Potek ene dostave:

**Nova dostava → (izhodna teža) → Vzorčenje → Suho tehtanje → zaključeno**

Pri vsaki aktivni dostavi piše, kaj še manjka: *Čaka izhodno težo*, *Čaka vzorčenje* ali *Čaka suho tehtanje*.

### 6.1 Nova dostava

1. Pritisni **NOVA DOSTAVA**.
2. Vnesi:
   - **Evidenčna številka** – aplikacija jo predlaga sama v obliki **mesec-leto-zaporedna** (npr. `1-27-15`). Mesec in leto sta iz današnjega datuma, zaporedna številka se nadaljuje od zadnje vnesene dostave (tudi ob novem mesecu ali letu, npr. `12-26-14` → `1-27-15`). Številko lahko ročno popraviš in naslednja se nadaljuje od nje – tako jo npr. ob začetku kurilne sezone ponastaviš na 1 (`1-27-1` → naslednja `1-27-2`).
   - **Dobavitelj**,
   - **Registrska tablica** – vpisuješ samo črke in številke, aplikacija sama doda pomišljaje in velike črke v obliki `XX-YY-YYY` (npr. `KR-AB-123`; prva dva znaka sta črki).
3. Pri **Tehtanje 1** vnesi:
   - **ID tehtanja**,
   - **Datum in ura prihoda** – tapni polje, izberi datum v koledarju in nato uro,
   - **Vhodna teža (kg)** – 4 ali 5 mest (1000–99999 kg),
   - **Izhodna teža (kg)** – lahko tudi kasneje; 4 ali 5 mest in nižja od vhodne teže.
4. Če tovornjak pripelje **več prikolic**, za vsako pritisni **DODAJ TEHTANJE (PRIKOLICA)** in vnesi njeno tehtanje.
5. Pritisni **SHRANI DOSTAVO**.

Neto teža se izračuna sama (vhodna − izhodna), pri več tehtanjih kot vsota.

### 6.2 Dopolnitev izhodne teže

Ko je tovornjak stehtan pri odhodu, pri dostavi pritisni **Dopolni izhodno težo** (ali **Uredi dostavo**) in vpiši izhodno težo.

### 6.3 Vzorčenje

Vzorčenje je možno že po prvem stehtanem tehtanju.

1. Pri dostavi pritisni **Vzorčenje**.
2. Izberi **prost komplet posod** (vsak komplet ima 3 posode; zasedeni so označeni).
3. Vnesi **mokre teže** vseh treh posod v gramih – **teža vključuje posodo**.
4. Izberi **začetek sušenja** (tapni polje → koledar → ura).
5. Pritisni **SHRANI VZORČENJE**.

### 6.4 Suho tehtanje

Suho tehtanje je možno, ko so vnesene **izhodne teže vseh tehtanj** dostave.

1. Pri dostavi pritisni **Suho tehtanje**.
2. Za vsako posodo vnesi **suho težo s posodo (g)**. Teže praznih posod (tare) ima aplikacija shranjene – nastavlja jih administrator.
3. Izberi **datum in uro suhega tehtanja** (tapni polje → koledar → ura; ne sme biti pred začetkom sušenja).
4. Aplikacija sproti izračuna **vlago** vsake posode in **povprečno vlago** treh vzorcev.
5. Pritisni **ZAKLJUČI SUHO TEHTANJE**. Dostava se premakne v **ZGODOVINA DOSTAV** in si zapomni tare, s katerimi je bila izračunana (kasnejša sprememba tar je ne spremeni).

Veljati mora: mokra teža ≥ suha teža > teža prazne posode.

### 6.5 Zgodovina, popravki in brisanje

- V **ZGODOVINA DOSTAV** so zaključene dostave z neto težo in vlago. Za popravek odpri dostavo (**Uredi suho tehtanje** / **Odpri podatke dostave**).
- **Pošlji** pošlje vse prikazane zaključene dostave na strežnik. Neznani dobavitelji se preskočijo in so navedeni v obvestilu; ob ponovnem pritisku se vse prikazane dostave pošljejo znova.
- **Potek dostave ▼** prikaže, kdo je kdaj kaj vnesel ali spremenil.
- **Izbriši dostavo** dostavo odstrani iz prikaza; v administraciji (ADMIN → SEKANCI) ostane shranjena.
- Če spremeniš mokre teže, posode ali začetek sušenja, se zaključeno suho tehtanje razveljavi in ga je treba ponoviti.

---

## 7. Obhod biomasne kotlovnice

Obhod se opravi vsak dan v dnevni izmeni. V glavnem meniju izberi **OBHOD**.

### 7.1 Začetek in nadaljevanje

- **ZAČNI OBHOD** začne nov obhod (datum, ura in uporabnik se zapišejo sami).
- Če je bil danes obhod že opravljen, aplikacija opozori, kdo in kdaj ga je opravil – nov obhod lahko vseeno začneš.
- Vsak odgovor se shrani takoj. Če obhod prekineš (zapreš aplikacijo, se odjaviš), ga kasneje nadaljuješ z **NADALJUJ**. Nedokončan obhod lahko tudi **zavržeš**.
- Obhod je vezan na uporabnika, ki ga je začel – drug uporabnik ga ne more nadaljevati ali popravljati (lahko ga samo pogleda).

### 7.2 Izpolnjevanje

- Na zaslonu so aktivne kontrolne točke iz prenesenega šifranta, razdeljene po prostorih. Sestavljene postavke (npr. hidravlika štokerja) imajo podtočke. Če šifrant kontrolnih točk ni na voljo, ga prenesi v nastavitvah.
- Pri vsaki točki pritisni **✔** (OK) ali **✖** (ni OK). Odgovor lahko kadarkoli zamenjaš.
- Pri **✖** se odpre polje **Komentar (neobvezno)**.
- Zgoraj desno je napredek glede na trenutno aktivne kontrolne točke.
- Ko so odgovorjene vse točke, pritisni **ZAKLJUČI OBHOD**. Prikaže se povzetek: *vse OK* ali seznam napak s komentarji.

### 7.3 Zgodovina in popravki

- Pod gumbom je **Zgodovina obhodov** (datum, uporabnik, *Vse OK* / *Napak: N*). Obhod odpreš z dotikom.
- Gumb **Pošlji obhode** pošlje vse zaključene, neizbrisane in še neposlane obhode s te naprave. Po uspešnem pošiljanju so označeni kot poslani; ob napaki ostanejo neposlani.
- Svoj zaključen obhod lahko še popraviš ali izbrišeš (**Izbriši obhod** na dnu obhoda), dokler ni poslan na strežnik. Popravki se shranijo sproti.
- Izbrisan obhod izgine iz zgodovine, admin pa ga še vidi.
- Prejšnji odgovori ohranijo zapisano besedilo tudi, če se šifrant spremeni ali točka ni več aktivna.

### 7.4 Vrstni red obhoda

- **NASTAVITVE → Vrstni red obhoda**: s puščicama gor/dol uredi vrstni red postavk, kot hodiš po kotlovnici, in pritisni **Shrani**.
- Postavk ni mogoče izpustiti – obhod vedno zajame vse. Sestavljene postavke se premikajo skupaj s podtočkami.
- **Privzeti vrstni red** vrne vrstni red, kot je na papirnem obrazcu.

---

## 8. Administracija

### 8.1 Prijava administratorja

Na prijavnem zaslonu **5-krat hitro tapni logotip ENOS** (v približno 2 sekundah). Za kratek čas se prikaže **Admin prijava** – tapni jo in vnesi admin PIN.

### 8.2 Admin meni

| Gumb | Namen |
|---|---|
| **UPORABNIKI** | Dodajanje in brisanje uporabnikov, sprememba PIN-ov (tudi svojega) |
| **ZGODOVINA** | Podmeni **DOGODKI**, **ŠTEVCI** (vpisi odčitkov), **SEKANCI** (dostave in statistika) in **OBHODI** |
| **NASTAVITVE** | Podmeni **NASLOV STREŽNIKA**, **ZAČETNA STANJA (TEST)**, **TEŽE POSOD ZA SEKANCE** in **PONASTAVITEV** |

### 8.3 Uporabniki

- **Dodaj uporabnika**: vnesi ime, ID uporabnika (npr. `MIHA` ali `MIHA_1`) in začetni PIN.
- **Spremeni PIN** pri uporabniku nastavi nov PIN.
- **Izbriši uporabnika** – njegova zgodovina vpisov ostane shranjena.

### 8.4 Zgodovina → Dogodki in Zgodovina → Števci

- **DOGODKI**: prijave, spremembe PIN-ov, rutin in nastavitev, opozorila »Shrani vseeno«, izbrisi podatkov in drugi administrativni dogodki.
- **ŠTEVCI**: vpisi odčitkov.
- Na obeh zaslonih so filtri po obdobju (**Danes**, **7 dni**, **Vse**), uporabniku, lokaciji in iskanje.
- Tap na vpis prikaže podrobnosti (čas, uporabnik, lokacija, števec, vrednost).
- **Izbriši vse** (samo pri ŠTEVCI) izbriše vse vnose na napravi – uporabljaj samo, če res veš, kaj delaš.

### 8.5 Zgodovina → Sekanci

- **ZGODOVINA**: vse dostave (aktivne, zaključene, izbrisane), iskanje po številki, dobavitelju, registraciji ali ID tehtanja, razvrščanje in obdobje.
- **STATISTIKA**: po dobaviteljih – število dostav, skupna masa, min./maks./povprečna in tehtana povprečna vlaga.

### 8.6 Zgodovina → Obhodi

- Vsi obhodi (tudi nedokončani in tisti, ki so jih uporabniki izbrisali) z datumom, uporabnikom in rezultatom.
- Admin lahko **popravi** ali **izbriše** katerikoli obhod (tudi poslanega – popravljen se ob naslednjem pošiljanju ponovno pošlje). Pri obhodu je zapisano, kdo ga je nazadnje popravil.
- Obhod, ki ga je izbrisal uporabnik, lahko admin **obnovi** ali **izbriše dokončno**.

### 8.7 Nastavitve → Naslov strežnika

Pritisni **NASLOV STREŽNIKA**, vpiši naslov in **Shrani**. **Privzeto** vrne tovarniški naslov (`http://192.168.7.16:5077/`). Naslov spreminjaj samo po navodilu informatikov.

### 8.8 Nastavitve → Začetna stanja (test)

Za testiranje: **Naloži začetna stanja** zapiše vrednosti vseh števcev dnevnega poročila kot neposlane odčitke uporabnika „Uvoz“. Pregledaš, popraviš ali izbrišeš jih enako kot pri Pregledu popisa in jih pošlješ z **Pošlji**. Gumb za nalaganje je viden samo, ko ni neposlanih uvoženih odčitkov.

### 8.9 Nastavitve → Teže posod za sekance

- Tara prazne posode v gramih za posode **1–12** (4 kompleti po 3 posode). Pod vsakim poljem je napisana privzeta vrednost.
- Vnesi tehtano taro in pritisni **SHRANI**. Prazno polje (ali enaka vrednost kot privzeta) pomeni privzeto vrednost.
- Tare so vidne samo tukaj; strojnik jih pri suhem tehtanju ne vidi in ne vnaša.
- Spremembe veljajo za **nova** suha tehtanja; zaključene dostave obdržijo tare, s katerimi so bile izračunane.

### 8.10 Nastavitve → Ponastavitev

Brisanje podatkov na **tej napravi** (podatkov, ki so že na strežniku, to ne briše). Pri vsaki možnosti je napisano, koliko podatkov je na napravi.

**1) Izbriši izbrane podatke** – označi, kaj želiš izbrisati, in pritisni **IZBRIŠI IZBRANO**:

| Možnost | Kaj se izbriše |
|---|---|
| **Odčitki števcev** | vsi odčitki; če kateri še niso poslani, je to izpisano z rdečo |
| **Dostave sekancev** | vse dostave, vzorčenja in zgodovina (evidenčna številka nato začne pri 1) |
| **Obhodi biomasne kotlovnice** | vsi obhodi, tudi nedokončani |
| **Dnevnik dogodkov** | zgodovina prijav, vpisov, opozoril in sprememb |
| **Predpomnilnik** | začasne datoteke (varno) |

Uporabniki, PIN-i, rutine, vrstni red obhoda, naslov strežnika in teže posod **ostanejo**. Pred brisanjem se pokaže seznam, kaj bo izbrisano, in opozorilo, če so med odčitki neposlani. Izbris se zabeleži v dnevnik.

**2) Ponastavi aplikacijo** – izbriše **vse** (tudi uporabnike, PIN-e, rutine, naslov strežnika in teže posod), enako kot *Počisti shrambo* v nastavitvah Androida. Potrditi je treba dvakrat. Aplikacija se zapre; ob naslednjem zagonu je kot na novo nameščena.

---

## 9. Pogoste težave

| Težava | Rešitev |
|---|---|
| *»Strežnik ni dosegljiv …«* | Naprava ni v službenem omrežju. Poveži se v službeni Wi-Fi in pošlji znova. Odčitki ostanejo shranjeni. |
| *»Strežnik še ne pozna: …«* | Ta števec še ni dodan na strežniku. Odčitek ostane neposlan, dokler ga informatiki ne dodajo. |
| *»Izbrana rutina … ne vsebuje nobenega števca«* | Rutina je prazna za to lokacijo – v Nastavitvah jo uredi ali pri Prikaz izberi **Vsi števci**. |
| Pri vpisu se pojavi *Preveri vrednost* | Preveri odčitek. Če je pravilen (zamenjan števec, ustavljena naprava), izberi **SHRANI VSEENO**. |
| Pozabljen PIN | Administrator ga nastavi v **UPORABNIKI → Spremeni PIN**. |
| Suhega tehtanja ni mogoče zaključiti | Najprej vnesi izhodne teže vseh tehtanj in preveri, da velja mokra ≥ suha > teža prazne posode. |
| Nova tablica / začetek uporabe | Pred pravo uporabo počisti testne podatke: *Nastavitve telefona → Aplikacije → ENOS PTE → Shramba → Počisti podatke*. S tem se ponastavijo tudi PIN-i in rutine. |
