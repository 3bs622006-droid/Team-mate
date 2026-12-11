# TeamMate

**TeamMate** is a collaborative project and task management Android application built with **Kotlin**, **Jetpack Compose**, and **Firebase**. It helps student teams and project groups organize deliverables, track member contributions, manage deadlines, and stay synchronized in real time.

---

## Key Features

* **Authentication & User Profiles:** Seamless Sign Up, Sign In, and persistent user sessions powered by Firebase Authentication, complete with customizable user profiles (Full Name, Academic ID, and Team Role).
* **Real-Time Dashboard:** Live overview of active projects, overall completion metrics, upcoming task deadlines, and quick-access navigation across the workspace.
* **Project & Task Management:** Create and manage projects with course codes and deadlines, assign tasks to team members, track completion progress, and filter deliverables dynamically.
* **Interactive Calendar & Agenda:** Month-view calendar with color-coded event indicators (`Task Deadlines`, `Milestones`, `Meetings`, and `Reminders`), category filters, a quick **Today** jump button, and custom event creation.
* **Team & Contribution Analytics:** Real-time team directory displaying member roles, active task counts, and individual completion percentages calculated strictly against active projects.
* **Live Cloud Synchronization:** Real-time Firestore listeners (`TeamMateState`) keep all screens (`Dashboard`, `Projects`, `Calendar`, `Team`, and `Profile`) instantly updated across devices.

---

## Tech Stack

* **Language:** Kotlin
* **UI Toolkit:** Jetpack Compose (Material 3)
* **Architecture:** Unidirectional Data Flow (UDF) with ViewModel, `StateFlow`, and centralized reactive state (`TeamMateState`)
* **Backend & Database:** Firebase Authentication & Cloud Firestore
* **Date & Time Handling:** `java.time` (`LocalDate`, `YearMonth`, case-insensitive `DateTimeFormatterBuilder`)

---

## Project Structure

```text
com.example.teammate
├── state/
│   └── TeamMateState.kt          # Centralized reactive state & Firestore real-time sync
├── ui/
│   ├── auth/                     # Login, Registration & AuthRepository
│   ├── dashboard/                # Overview metrics & upcoming deadlines
│   ├── projects/                 # Project list, details, task assignment & progress
│   ├── calendar/                 # Interactive monthly calendar, filters & agenda
│   ├── team/                     # Team members & contribution analytics
│   ├── profile/                  # User profile, stats & account settings
│   ├── navigation/               # Bottom navigation & screen routing
│   └── theme/                    # Color palette, typography & Material 3 theme
```

---

## Getting Started

### Prerequisites
* **Android Studio** (Ladybug or newer recommended)
* **JDK 17+**
* An active **Firebase Project** with **Authentication** (Email/Password) and **Cloud Firestore** enabled

### Installation & Setup
1. **Clone the repository:**
   ```bash
   git clone https://github.com/abdulrahmanmohammedd/Team-mate.git
   cd Team-mate
   ```
2. **Configure Firebase:**
    * Download your `google-services.json` file from the Firebase Console.
    * Place it inside the `app/` directory (`app/google-services.json`).
3. **Build & Run:**
    * Open the project in Android Studio.
    * Let Gradle sync all dependencies, then run the app on an emulator or physical Android device (API 26+).

---

## Contributors

* **Abdelrahman Mohamed** — [@abdulrahmanmohammedd](https://github.com/abdulrahmanmohammedd)
* **Ahmed Reda** — [@Ahmedredaa119](https://github.com/Ahmedredaa119)
* **Asmaa Attia** — [@AsmaaAttua](https://github.com/AsmaaAttua)
* **Asmaa Elappasy** — [@asmaaelaappasy](https://github.com/asmaaelaappasy)
* **Kholoud Rashed** — [@KholoudRashed14](https://github.com/KholoudRashed14)
* **Norhan Khaled** — [@norhanKhaled112](https://github.com/norhanKhaled112)