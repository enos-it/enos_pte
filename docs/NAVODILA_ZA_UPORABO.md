# ENOS PTE – navodila za uporabo

Aplikacija ENOS PTE je namenjena popisu števcev na lokacijah **Jesenice** in **Bela** ter vodenju dostav **sekancev** (tehtanje, vzorčenje, sušenje). Odčitki števcev se po pregledu pošljejo na strežnik, iz katerega se pripravlja dnevno poročilo.

---

## Vsebina

1. [Prijava](#1-prijava)
2. [Glavni meni](#2-glavni-meni)
3. [Števci – vpis odčitkov](#3-števci--vpis-odčitkov)
4. [Pregled popisa in pošiljanje na strežnik](#4-pregled-popisa-in-pošiljanje-na-strežnik)
5. [Nastavitve – PIN in rutine](#5-nastavitve--pin-in-rutine)
6. [Sekanci](#6-sekanci)
7. [Administracija](#7-administracija)
8. [Pogoste težave](#8-pogoste-težave)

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
| **ŠTEVCI** | Vpis in pregled odčitkov |
| **SEKANCI** | Dostave, vzorčenje in zgodovina |
| **NASTAVITVE** | Sprememba PIN-a in rutine |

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
4. Pritisni **Pošlji na strežnik (N)**.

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
3. Spodaj (**2) Dodaj/odstrani števce**) izberi lokacijo in označi števce. Pomagaš si z iskanjem (**Išči števec**) ter gumboma **Izberi vse** / **Odstrani vse** pri skupini.
4. Zgoraj (**1) Rutina, po kateri gre auto-next**) uredi vrstni red s puščicama gor/dol.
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
   - **Evidenčna številka** (oblika npr. `26-11-22`),
   - **Dobavitelj**,
   - **Registrska tablica**.
3. Pri **Tehtanje 1** vnesi:
   - **ID tehtanja**,
   - **Datum in ura prihoda** (oblika `DD.MM.LLLL UU:MM`),
   - **Vhodna teža (kg)**,
   - **Izhodna teža (kg)** – lahko tudi kasneje.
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
4. Vnesi **začetek sušenja** (`DD.MM.LLLL UU:MM`).
5. Pritisni **SHRANI VZORČENJE**.

### 6.4 Suho tehtanje

Suho tehtanje je možno, ko so vnesene **izhodne teže vseh tehtanj** dostave.

1. Pri dostavi pritisni **Suho tehtanje**.
2. Za vsako posodo vnesi:
   - **suho težo s posodo (g)**,
   - **taro prazne posode (g)** – shrani se tudi za naslednje dostave.
3. Vnesi **datum in uro suhega tehtanja** (ne sme biti pred začetkom sušenja).
4. Aplikacija sproti izračuna **vlago** vsake posode in **povprečno vlago** treh vzorcev.
5. Pritisni **ZAKLJUČI SUHO TEHTANJE**. Dostava se premakne v **ZGODOVINA DOSTAV**.

Veljati mora: mokra teža ≥ suha teža > tara > 0.

### 6.5 Zgodovina, popravki in brisanje

- V **ZGODOVINA DOSTAV** so zaključene dostave z neto težo in vlago. Za popravek odpri dostavo (**Uredi suho tehtanje** / **Odpri podatke dostave**).
- **Potek dostave ▼** prikaže, kdo je kdaj kaj vnesel ali spremenil.
- **Izbriši dostavo** dostavo odstrani iz prikaza; v administraciji (ADMIN → SEKANCI) ostane shranjena.
- Če spremeniš mokre teže, posode ali začetek sušenja, se zaključeno suho tehtanje razveljavi in ga je treba ponoviti.

---

## 7. Administracija

### 7.1 Prijava administratorja

Na prijavnem zaslonu **5-krat hitro tapni logotip ENOS** (v približno 2 sekundah). Za kratek čas se prikaže **Admin prijava** – tapni jo in vnesi admin PIN.

### 7.2 Admin meni

| Gumb | Namen |
|---|---|
| **UPORABNIKI** | Dodajanje in brisanje uporabnikov, sprememba PIN-ov (tudi svojega) |
| **ZGODOVINA** | Pregled vseh vpisov in dogodkov |
| **SEKANCI** | Zgodovina vseh dostav in statistika dobaviteljev |
| **NASLOV STREŽNIKA** | Naslov strežnika, na katerega se pošiljajo odčitki |

### 7.3 Uporabniki

- **Dodaj uporabnika**: vnesi ime, ID uporabnika (npr. `MIHA` ali `MIHA_1`) in začetni PIN.
- **Spremeni PIN** pri uporabniku nastavi nov PIN.
- **Izbriši uporabnika** – njegova zgodovina vpisov ostane shranjena.

### 7.4 Zgodovina (aktivnost)

- Zavihki **Vpisi**, **Dogodki**, **Sekanci**.
- Filtri po obdobju (**Danes**, **7 dni**, **Vse**), uporabniku, lokaciji in iskanje.
- Tap na vpis prikaže podrobnosti (čas, uporabnik, lokacija, števec, vrednost).
- **Izbriši vse** izbriše vse vnose na napravi – uporabljaj samo, če res veš, kaj delaš.

### 7.5 Sekanci (admin)

- **ZGODOVINA**: vse dostave (aktivne, zaključene, izbrisane), iskanje po številki, dobavitelju, registraciji ali ID tehtanja, razvrščanje in obdobje.
- **STATISTIKA**: po dobaviteljih – število dostav, skupna masa, min./maks./povprečna in tehtana povprečna vlaga.

### 7.6 Naslov strežnika

Pritisni **NASLOV STREŽNIKA**, vpiši naslov in **Shrani**. **Privzeto** vrne tovarniški naslov (`http://192.168.7.16:5077/`). Naslov spreminjaj samo po navodilu informatikov.

---

## 8. Pogoste težave

| Težava | Rešitev |
|---|---|
| *»Strežnik ni dosegljiv …«* | Naprava ni v službenem omrežju. Poveži se v službeni Wi-Fi in pošlji znova. Odčitki ostanejo shranjeni. |
| *»Strežnik še ne pozna: …«* | Ta števec še ni dodan na strežniku. Odčitek ostane neposlan, dokler ga informatiki ne dodajo. |
| *»Izbrana rutina … ne vsebuje nobenega števca«* | Rutina je prazna za to lokacijo – v Nastavitvah jo uredi ali pri Prikaz izberi **Vsi števci**. |
| Pri vpisu se pojavi *Preveri vrednost* | Preveri odčitek. Če je pravilen (zamenjan števec, ustavljena naprava), izberi **SHRANI VSEENO**. |
| Pozabljen PIN | Administrator ga nastavi v **UPORABNIKI → Spremeni PIN**. |
| Suhega tehtanja ni mogoče zaključiti | Najprej vnesi izhodne teže vseh tehtanj in preveri, da velja mokra ≥ suha > tara. |
| Nova tablica / začetek uporabe | Pred pravo uporabo počisti testne podatke: *Nastavitve telefona → Aplikacije → ENOS PTE → Shramba → Počisti podatke*. S tem se ponastavijo tudi PIN-i in rutine. |
