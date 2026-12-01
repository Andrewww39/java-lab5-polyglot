# Java Lab 5 Polyglot Interop

## Опис проєкту

Цей проєкт демонструє двосторонню взаємодію між Java 25 та Kotlin 2.3.0 в межах єдиного Gradle-модуля з компіляцією байткоду під JVM 25. Архітектура реалізує оптимізатор динамічного каталогу та цінових стратегій, що поєднує декларативні моделі даних Java, сувору перевірку nullability через JSpecify та асинхронну обробку запитів у Kotlin на віртуальних потоках Project Loom.

Основні компоненти проєкту:

1. Java-модуль у пакеті `ua.kpi.comsys.polyglot.java` містить `package-info.java` з анотацією `@NullMarked`, незмінні записи `ProductBatchQuery` і `PricingSummary` з компактними конструкторами валідації, а також `JavaProductRepository` із методом `findBasePrice`, позначеним `@Nullable` і таким, що імітує блокуючий I/O запит тривалістю від 150 до 250 мс.
2. Kotlin-модуль у пакеті `ua.kpi.comsys.polyglot.kotlin` містить extension-функцію `storeHeader` у файлі `JavaProductRepositoryExtensions.kt` та сервіс `ProductCatalogOptimizer`, що використовує `Executors.newVirtualThreadPerTaskExecutor` як диспетчер корутин і надає Java-сумісний фасад через `@JvmStatic`, `@JvmOverloads`, `@Throws` і `CompletableFuture`.
3. Java-клієнт `ua.kpi.comsys.java.HybridApp` викликає Kotlin extension-функцію через згенерований клас `JavaProductRepositoryExtensionsKt`, створює екземпляр `ProductCatalogOptimizer` і отримує підсумок пакетної оцінки товарів із дефолтними параметрами.
4. Компілятор Kotlin налаштований із параметром `-Xjspecify-annotations=strict`, що гарантує коректну обробку анотацій JSpecify `@NullMarked` і `@Nullable` під час компіляції.

## Розрахунок варіанта

Номер варіанта визначається за формулою `V = N mod 3`, де `N` є порядковим номером у списку групи, а `V` є номером варіанта.

Для `V = 2`, наприклад при `N = 2`, обчислення має вигляд `2 mod 3 = 2`, що відповідає Варіанту 2: Оптимізатор динамічного каталогу та цінових стратегій.

## Збірка, тестування та запуск

Для Linux та macOS:

```bash
./gradlew build
./gradlew test
./gradlew run
```

Для Windows PowerShell:

```powershell
.\gradlew.bat build
.\gradlew.bat test
.\gradlew.bat run
```

## Перевірка версії байткоду через javap

Після збірки проєкту можна переконатися, що як Java-класи, так і Kotlin-класи скомпільовані у формат байткоду Java 25 з `major version: 69`:

```powershell
javap -v build/classes/java/main/ua/kpi/comsys/polyglot/java/JavaProductRepository.class | Select-String "major version"
javap -v build/classes/java/main/ua/kpi/comsys/java/HybridApp.class | Select-String "major version"
javap -v build/classes/kotlin/main/ua/kpi/comsys/polyglot/kotlin/ProductCatalogOptimizer.class | Select-String "major version"
javap -v build/classes/kotlin/main/ua/kpi/comsys/polyglot/kotlin/JavaProductRepositoryExtensionsKt.class | Select-String "major version"
```

Для Linux та macOS замість `Select-String` використовується `grep "major version"`. Усі чотири команди мають вивести `major version: 69`.
