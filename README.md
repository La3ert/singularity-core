# Singularity Core (`singularitycore`)

Самописный Core-мод для сборки **Singularity Protocol** (**Minecraft 1.21.1**, **NeoForge `21.1.269`**, **Java 21**, **ModDevGradle**).

## Требования

- **JDK 21** (Eclipse Temurin 21 или аналог).
- В Windows убедитесь, что `JAVA_HOME` указывает на JDK 21, если в `PATH` установлена более старая Java.

## Команды

```powershell
# Сборка JAR (build/libs/singularitycore-<version>.jar)
.\gradlew.bat build

# Запуск тестового клиента
.\gradlew.bat runClient

# Генерация data-ресурсов
.\gradlew.bat runData
```

## Планируемые модули

1. **Модуль 1 — Индустриальная база (замена Thermal):** Стартовый генератор, Индукционный Сплавщик, Индустриальный Пресс, единые модули улучшений.
2. **Модуль 2 — Добыча и Переплавка:** Майнинг-мир, Рудокопы Т1–Т5 (виртуальная добыча + линзы-фильтры), Рудоплавы Т1–Т5 + расходуемые Катализаторы Удачи I–V (`DataComponents`).
3. **Модуль 3 — Материя:** Генераторы Материи (Т1–Т4, без мин. порога FE/t, `long` энергия), нерасходуемые Образцы и 8 тиров Материи.
4. **Модуль 4 — Космос (`Ad Astra`):** Орбитальный Коллектор, Солнечные Панели Т1–Т6 и Солнечный Агрегатор (90% в атмосфере / 100% в космосе).
5. **Модуль 5 — Контроль реакторов (`FTB Teams`) и лимиты Mekanism:** 3 Mixin'а габаритов (`10×10×10` Fission / `9×9×17` Турбина / `9×9×9` Бойлер) + Сборочный Цех Энергоядер с прогрессивной ценой на команду.

## Релиз в `modpack`

1. Поднимите `mod_version` в `gradle.properties`, закоммитьте и поставьте тег `v<version>`:
   ```powershell
   git tag v0.1.0
   git push origin main --tags
   ```
2. GitHub Actions автоматически соберёт `singularitycore-<version>.jar` и опубликует его в GitHub Releases.
3. В репозитории `modpack` подключите/обновите `.jar` через `..\tools\packwiz.exe url add` и выполните `packwiz refresh`.
