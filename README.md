# QuizMaster (Android — Kotlin, CountDownTimer, Score Logic & Results Review)

A Material 3 timed multiple-choice quiz app built in Kotlin featuring **CountDownTimer**, **score & accuracy calculation**, **conditional feedback**, **answer review RecyclerView**, **persistent High Score (`SharedPreferences`)**, and optional **Open Trivia DB REST API** integration via Retrofit.

## Features Implemented
- **Topic & Quiz Setup** (`All Topics`, `Android & Kotlin`, `Science & Tech`, `General Knowledge`; 5 or 10 questions; optional Live OpenTDB API toggle with instant offline question bank fallback)
- **20-Second `CountDownTimer`** per question with live `LinearProgressIndicator` and low-time warning color
- **Interactive Answer Selection**: Immediate conditional highlighting (green correct / red incorrect) and timeout handling
- **Results & Full Answer Review**: Score summary, grade evaluation, persistent High Score, Share Score (`Intent.ACTION_SEND`), and `ReviewAdapter` RecyclerView showing every question and answer status
- **Tests**: Unit tests (`QuizEngineTest`) + Robolectric end-to-end flow/timer/review tests (`QuizEndToEndRobolectricTest`)
