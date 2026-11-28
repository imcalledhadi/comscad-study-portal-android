# Comscad Portal - Android app (Kotlin + Jetpack Compose)

Native Android version of the student study resources portal.
Backend: **Google Cloud Firestore** (Database) + **Cloudinary** (25 GB Free File Storage, no credit card required).

## Software & SDK Versions

- **Kotlin:** `2.1.20` | **Android Gradle Plugin (AGP):** `8.7.3` | **Java:** `17`
- **Android SDK:** `minSdk 24`, `compileSdk 35`, `targetSdk 35`
- **Jetpack Compose BOM:** `2024.12.01` | **Navigation Compose:** `2.8.5`
- **Firebase BOM:** `33.9.0` | **OkHttp:** `4.12.0` | **Retrofit:** `2.11.0` | **Coil:** `2.7.0`

## Quick Setup (100% Free, No Credit Card)

## Screenshots

| Home / Courses | Resources | Details |
| :---: | :---: | :---: |
| ![Screen 1](screenshots/Screenshot_20261128_194857.jpg) | ![Screen 2](screenshots/Screenshot_20261128_194904.jpg) | ![Screen 3](screenshots/Screenshot_20261128_194910.jpg) |

### 1. Cloud Firestore (Database)
1. In your Firebase Console for `comscad`, make sure **Firestore Database** is enabled (Click **Build ▸ Firestore Database ▸ Create database**).
2. Go to the **Rules** tab, paste the rules from `firestore.rules`, and click **Publish**.
3. Under **Build ▸ Authentication ▸ Sign-in method**, enable **Anonymous** sign-in (so app requests have valid authentication tokens).

### 2. Cloudinary (Free File Storage - 25 GB)
1. Sign up for free at [cloudinary.com](https://cloudinary.com/users/register_free) (no credit card needed).
2. On your Cloudinary Dashboard, copy your **Cloud name**.
3. Go to **Settings (gear icon ⚙) ▸ Upload presets** (under *Upload*):
   - Click **Add upload preset**.
   - Preset name: `comscad_uploads` (or any name you prefer).
   - **Signing Mode:** Select **Unsigned** *(important!)*.
   - Click **Save**.
4. Open `app/src/main/java/com/comscad/portal/CloudinaryConfig.kt` and paste your `CLOUD_NAME` and `UPLOAD_PRESET`.

### 3. Run the App
1. Open the project in **Android Studio**.
2. Click **Sync Project with Gradle Files**.
3. Press **Run ▶**.

---

## Architecture

- **Database:** **Google Cloud Firestore**
  - `courses` collection: courses, codes, department, and assigned instructors.
  - `instructors` collection: faculty members with profiles, ratings, and departments.
  - `resources` collection: study materials (past papers, quizzes, assignments, lab work, lecture slides) with download counts and approval status (`pending`, `approved`, `trash`).
- **File Uploads:** **Cloudinary** (via OkHttp REST upload)
  - PDF documents, past papers, images, and ZIP files upload directly to Cloudinary and get permanent HTTPS download URLs.
  - Fallback inline base64 storage is supported if offline.
- **Admin Portal:**
  - Passkey configured in `app/src/main/java/com/comscad/portal/FirebaseConfig.kt` (`ADMIN_PASSKEY`).
  - Supports approving pending student uploads, editing resources, moving to trash, restoring, and permanently deleting documents.

## 👤 Author

- **Muhammad Abdul Hadi** - [Portfolio](https://abdulhadi-portfolio.web.app/) · [GitHub](https://github.com/imcalledhadi) · [LinkedIn](https://www.linkedin.com/in/imcalledhadi/)
