# Читателски дневник

Android приложение (Kotlin) за водене на личен дневник на прочетените книги.
Курсов проект по „Мобилни приложения“, ФМИ, Пловдивски университет.

| | |
|---|---|
| Пакет | `bg.uni_plovdiv.fmi.mobileapps` |
| Min SDK / Target SDK | 24 (Android 7.0) / 37 |
| Език | Kotlin |
| Архитектура | MVVM + Repository + DI (Hilt) |
| Външно API | [Open Library Search API](https://openlibrary.org/dev/docs/api/search) (без ключ) |

## Идея

Много хора четат по няколко книги наведнъж и бързо забравят какво са прочели, какво им е харесало и какво искат да прочетат след това.
Приложението е малък **читателски дневник**: пазиш списък с книгите си, отбелязваш на какъв етап си с всяка от тях и си записваш бележки.

Не се налага ръчно преписване на заглавия: книгата се намира в каталога на **Open Library**, а заглавието, авторът и корицата се попълват автоматично.
Ако имаш книгата у дома, можеш да снимаш собственото си копие с камерата и да споделиш книгата с приятел.

## Как работи

### 1. Списък „Моите книги“ (начален екран)

- Показва всички запазени книги като карти: корица, заглавие, автор, статус (**Искам да я прочета**, **Чета**, **Прочетена**) и оценка със звезди, ако има такава (напр. „Прочетена · ★★★★☆“).
- Подредбата е по последна промяна: последно добавената или редактираната книга е най-отгоре.
- Списъкът се обновява сам. Данните идват от Room като `Flow`, превръщат се в `LiveData` и `ListAdapter` + `DiffUtil` анимира само променените редове.
- Когато няма книги, се показва празно състояние с подсказка „Натисни + за да добавиш първата“.
- **+** (FAB) отваря празна форма за нова книга.
- **Лупата** в горната лента отваря търсенето в Open Library.
- **Докосване** на карта отваря книгата за редакция.
- **Плъзгане** на карта наляво или надясно я изтрива. Появява се Snackbar с бутон **„Отмени“**, който връща книгата със същото `id` и същите дати.

### 2. Търсене в Open Library

- Пишеш заглавие, автор или ISBN (поне 2 символа) и натискаш „Търси“ на клавиатурата.
- Заявката е `GET https://openlibrary.org/search.json?q=...&fields=key,title,author_name,cover_i,first_publish_year&limit=20` през Retrofit + OkHttp. Взимат се само нужните полета, за да е отговорът малък.
- Отговорът (DTO) се превръща в модела `OnlineBook`:
  - резултати без заглавие се пропускат;
  - празните автори се махат, а останалите се съединяват със запетая;
  - от `cover_i` се строи URL на корицата `https://covers.openlibrary.org/b/id/<id>-M.jpg`.
- Резултатите показват корица (зарежда се с Coil), заглавие, автор и година на първо издание.
- Екранът има отделни състояния (`SearchUiState`): *очакване*, *зареждане* (прогрес), *резултати*, *няма резултати*, *грешка*.
- При грешка се показва конкретна причина: няма интернет, изтекло време, проблем в сървъра или непозната грешка. Бутонът **„Опитай пак“** повтаря последното търсене.
- Ново търсене отменя предишното, ако то още не е завършило.
- Резултатите се пазят във ViewModel-а, така че при завъртане на екрана заявката не се праща повторно.
- Докосване на резултат отваря формата за нова книга с попълнени заглавие, автор и корица.

### 3. Форма за книга (добавяне и редакция)

- Полета: **Заглавие** (задължително, до 200 символа), **Автор** (задължително, до 100), **Статус** (три бутона), **Оценка** (от 1 до 5 звезди, по желание) и **Бележки** (по желание, до 2000). Под текстовите полета има брояч на символите.
- **Валидация при „Запази“** (`BookFormValidator`):
  - празно поле → „Задължително поле“;
  - твърде дълъг текст → „Текстът е твърде дълъг“.
  - Грешката изчезва, щом започнеш да пишеш в съответното поле. Интервалите в началото и края се изрязват.
- **Запазване:** нова книга се добавя (Room `INSERT`), а съществуваща се обновява (`UPDATE`), като `updatedAt` се сменя. След успех формата се затваря.
- **Изтриване** (иконата кошче, само при редакция) иска потвърждение с диалог.
- **Корица и снимка:**
  - Бутонът **„Снимай“** иска разрешение за камерата по време на работа. Ако е отказано, се показва обяснение. Ако е отказано завинаги, има бутон към настройките на приложението.
  - Снимката се прави от системното приложение за камера (`TakePicture`) и се записва в личната папка на приложението (`files/photos`) през `FileProvider`.
  - Собствената снимка има предимство пред корицата от Open Library.
  - Снимката може да се махне. Старият файл се изтрива едва след „Запази“.
  - Ако излезеш без да запазиш, ненужната нова снимка се изтрива.
- **Споделяне** (иконата за споделяне): изпраща заглавието, автора, статуса, оценката и бележките като текст към всяко приложение (`ACTION_SEND`), а ако има снимка, я прикачва.
- Данните във формата оцеляват при завъртане на екрана (`SavedStateHandle` и ViewModel).

### 4. Съхранение на данните

- Локална база **Room** (`reading_diary.db`) с таблица `books`:
  - `id`, `title`, `author`, `status`, `rating`, `notes`
  - `cover_url`, `photo_path`
  - `created_at`, `updated_at`
- Данните остават след рестарт на приложението.
- Схемите на базата се пазят в `app/schemas`. Преходът от версия 1 към 2 (новата колона `photo_path`) е автоматична миграция, затова старите данни не се губят.
- Всички операции с базата и мрежата са `suspend` функции и се изпълняват извън главната нишка.

### 5. Тема

Material 3 с кафява „книжна“ палитра, в светла и тъмна тема според системната настройка. Всички текстове са в `strings.xml`.

## Архитектура

MVVM + Repository, с dependency injection чрез Hilt.

```mermaid
flowchart TD
    subgraph UI["UI слой (Fragments + ViewBinding)"]
        L[BookListFragment]
        D[BookDetailFragment]
        S[BookSearchFragment]
    end
    subgraph VM["ViewModel слой (LiveData)"]
        LVM[BookListViewModel]
        DVM[BookDetailViewModel]
        SVM[BookSearchViewModel]
    end
    R[BookRepository]
    subgraph DATA["Източници на данни"]
        DAO[BookDao<br/>Room / SQLite]
        RDS[BookRemoteDataSource<br/>Retrofit → Open Library]
        PS[PhotoStorage<br/>файлове + FileProvider]
    end

    L --> LVM
    D --> DVM
    S --> SVM
    LVM --> R
    DVM --> R
    DVM --> PS
    SVM --> R
    R --> DAO
    R --> RDS
```

- **UI (Fragments):** само показват състояние и предават действията на потребителя. Наблюдават `LiveData` с `viewLifecycleOwner`, за да не изтичат изгледи.
- **ViewModel:** държи състоянието на екрана, валидира, пуска корутини във `viewModelScope` и оцелява при завъртане.
- **Repository:** единствената точка за достъп до данните. Слага датите (`createdAt`/`updatedAt`) и скрива дали данните са локални или от мрежата.
- **Data:**
  - `BookDao` (Room);
  - `BookRemoteDataSource`, който превежда мрежовите грешки в `NetworkError`;
  - `PhotoStorage`.
- **DI (Hilt):**
  - `DatabaseModule` дава базата, DAO и репозиторито;
  - `NetworkModule` дава OkHttp, Retrofit и API-то;
  - ViewModel-ите са `@HiltViewModel`, а екраните са `@AndroidEntryPoint`.

### Структура на кода

```
app/src/main/java/bg/uni_plovdiv/fmi/mobileapps/
├── MainActivity.kt, ReadingDiaryApplication.kt
├── data/
│   ├── BookRepository.kt
│   ├── local/    Book, BookDao, AppDatabase, PhotoStorage
│   └── remote/   OpenLibraryApi, DTO-та, OnlineBook, BookRemoteDataSource
├── di/           DatabaseModule, NetworkModule
└── ui/
    ├── list/     BookListFragment, BookListViewModel, BookAdapter
    ├── detail/   BookDetailFragment, BookDetailViewModel, BookFormValidator
    └── search/   BookSearchFragment, BookSearchViewModel, OnlineBookAdapter
```

### Използвани библиотеки

| Библиотека | За какво |
|---|---|
| AndroidX Navigation + Safe Args | навигация между фрагментите с типизирани аргументи |
| Room (KSP) | локална база данни |
| Hilt (KSP) | dependency injection |
| Lifecycle (ViewModel, LiveData) | MVVM |
| Retrofit + Gson, OkHttp | REST заявки към Open Library |
| Coil | зареждане на кориците |
| Material Components 3 | UI и тема |

## Потребителски поток

```mermaid
flowchart LR
    A[Моите книги] -- "+" --> F[Нова книга]
    A -- лупа --> S[Търсене в Open Library]
    S -- избор на резултат --> F
    F -- "Търси онлайн" --> S
    A -- докосване на карта --> E[Редакция на книга]
    E -- Снимай --> C[Камера]
    E -- Сподели --> SH[Друго приложение]
    E -- Изтрий + потвърждение --> A
    F -- Запази --> A
    E -- Запази --> A
    A -- плъзгане --> X[Изтрита + Отмени]
```

Типичен сценарий:
1. Отваряш приложението. Списъкът е празен.
2. Натискаш лупата и търсиш „the hobbit“.
3. Избираш „The Hobbit – J.R.R. Tolkien, 1937“. Формата се отваря с попълнени заглавие, автор и корица.
4. Избираш статус „Чета“, пишеш бележка и натискаш „Запази“. Книгата се появява най-горе в списъка.
5. Когато я прочетеш, отваряш картата, сменяш статуса на „Прочетена“, даваш ѝ оценка от 1 до 5 звезди и по желание снимаш своето копие или я споделяш.

## Стъпки за стартиране

Нужни са **Android Studio** (последна версия, с AGP 9.x) и **JDK 17+**. Gradle Wrapper-ът е включен.

```bash
git clone https://github.com/MartinAndreev05/MobileApps2026--2401321049-.git
cd MobileApps2026--2401321049-
```

1. Отвори папката в Android Studio и изчакай Gradle Sync.
2. Пусни емулатор (API 24+) или свържи телефон.
3. Run ▶ `app`. От командния ред: `./gradlew installDebug` (на Windows `gradlew installDebug`).

Търсенето в Open Library изисква интернет. Всичко останало работи и офлайн.

### Тестове и проверки на кода

| Команда | Какво прави |
|---|---|
| `./gradlew testDebugUnitTest` | 55 JVM unit теста: репозитори, ViewModel-и, валидатор, оценка, мапване и грешки от мрежата (JUnit 4, Mockito-Kotlin, coroutines-test) |
| `./gradlew jacocoTestReport` | отчет за покритието: `app/build/reports/jacoco/jacocoTestReport/html/index.html` (около 37% от редовете, без генерирания код) |
| `./gradlew jacocoTestCoverageVerification` | проверява, че покритието на редовете е поне 15% |
| `./gradlew connectedDebugAndroidTest` | 8 инструментални теста на емулатор: 4 Espresso UI теста (добавяне, валидация, редакция, плъзгане + отмяна) и 4 Room DAO теста. Използват база в паметта. |
| `./gradlew lint` | Android Lint (0 забележки, грешка спира build-а) |
| `./gradlew ktlintCheck` / `ktlintFormat` | проверка и автоматично оправяне на стила (ktlint, `.editorconfig`) |
| `./gradlew detekt` | статичен анализ (detekt, `config/detekt/detekt.yml`), отчет в `app/build/reports/detekt/detekt.html` |
| `./gradlew check` | всичко горе без инструменталните тестове |

В debug версията е включен **LeakCanary**, който следи за изтичане на памет.

## Тестови акаунти

**Не са нужни.** Приложението няма регистрация и вход, а Open Library API не изисква ключ.

## Скрийншотове

| | Светла тема | Тъмна тема |
|---|---|---|
| Моите книги | <img src="screenshots/list_light.png" width="250"> | <img src="screenshots/list_dark.png" width="250"> |
| Редакция на книга | <img src="screenshots/detail_light.png" width="250"> | <img src="screenshots/detail_dark.png" width="250"> |
| Търсене в Open Library | <img src="screenshots/search_light.png" width="250"> | <img src="screenshots/search_dark.png" width="250"> |

## APK

Подписаният release APK е в [`apk/app-release.apk`](apk/app-release.apk) (около 2.2 MB, оптимизиран с R8).
Инсталира се на Android 7.0+ (изтегли файла и разреши „Инсталиране от непознати източници“) или с `adb install apk/app-release.apk`.

За собствен подписан build създай `keystore.properties` в корена на проекта (файлът е в `.gitignore` и не се качва):

```properties
storeFile=C:/път/до/release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

После пусни `./gradlew assembleRelease`. Вместо файла може да се ползват променливите на средата `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` и `RELEASE_KEY_PASSWORD`. Без тях release APK-ът се създава неподписан.
