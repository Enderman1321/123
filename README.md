# My Visuals

Wlasny mod Fabric na Minecraft 1.21.4 (tylko klient).

## Menu
Wszystko jest w jednym menu - **Right Shift** (zmiana w Ustawienia -> Sterowanie -> My Visuals).
Panele (ClickGUI): **HUD**, **Combat**, **Cosmetics**, **Wings** - LPM wlacza modul, PPM rozwija ustawienia, naglowek mozna przeciagac. Ustawienia zapisuja sie w `config/myvisuals.json`.

- HUD: FPS, wspolrzedne, licznik zabojstw
- Kill FX: 5 stylow animacji zabojstwa + przycisk "Test effect"
- Cape: 4 style peleryny (pliki `textures/cape0..3.png`, 64x32)
- Wings: 3 style skrzydel (Angel, Dragon, Butterfly), animacja (szybsze machanie w powietrzu, fale na piorach), slad czasteczek, kolor (w tym Rainbow), rozmiar, predkosc machania, glow

Peleryna i skrzydla sa widoczne tylko u Ciebie (mod jest kliencki).

## Budowanie przez GitHub
1. Wrzuc wszystkie pliki do nowego repozytorium (pliki w glownym katalogu, razem z `.github`).
2. Zakladka **Actions** -> workflow "Build mod".
3. Pobierz artefakt **myvisuals-jar**, wypakuj jar do folderu `mods`
   (potrzebny Fabric Loader + Fabric API dla 1.21.4).
