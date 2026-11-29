# PM SHRI Smart Timetable – Android app (v2.0)

## Included functionality
- Teacher-wise timetable for all 18 teachers in the uploaded 2026–27 Teacher Wise workbook.
- Class-wise timetable for Classes 1–10, derived from the same teacher-wise sheet.
- Independent alert, English voice, and 2-minute advance-warning switches for each selected teacher or class profile.
- Searchable teacher/class selector.
- Portrait day cards and landscape 3-column day-card layout; Android recreates the screen on rotation and preserves the selected profile.
- Offline timetable data bundled in `app/src/main/assets/timetable.json`.
- Weekly alarms Monday–Saturday, winter timings: 10:15, 11:00, 11:45, 12:30, 13:45, 14:30, 15:15. Lunch 13:15–13:45.
- Re-schedules after device restart and after each alert.
- Teacher voice label can be customized (example: “Kishan Sir”).

## Voice patterns
Class profile: “Class Nine. Third period. Mathematics by Rajendra Sir.”
Teacher profile: “Kishan Sir, your next period, Third period, Class Nine – Mathematics.”

Teacher-wise greeting names and class-wise teacher labels are independently editable in each teacher profile. Rajendra Kishan defaults to “Kishan Sir” for teacher-wise greetings and “Rajendra Sir” in class announcements. Change labels such as “Ma’am” as needed.

## Build with GitHub Actions
1. Upload the contents of this project folder to the root of your GitHub repository (including the `.github` folder).
2. Commit to the `main` branch.
3. Open **Actions** → **Build PM SHRI Smart Timetable APK**.
4. Wait for a green check, open the successful run, and download the `PMSHRI-SmartTimetable-APK` artifact.
5. Extract the ZIP to get `app-debug.apk`.

## Install / update
This project keeps the same Android package ID as the earlier Class IX Period Alert (`com.pmshri.classixalert`) so it is the same app family. Because GitHub-hosted debug builds use a new debug signing key on each run, uninstall the previous debug APK before installing this new APK. This removes the previous app's saved alert settings; configure profiles again after installation.

Grant notification permission and Alarms & reminders / exact-alarm access. Some Android brands also require allowing background activity or unrestricted battery use for reliable alarms.

## Source workbook
Timetable data was read from `TIME TABLE SESSION II (2026-27) - III.xlsx`, sheet `Teacher Wise`. Class-wise views are derived from the teacher-wise entries. Empty timetable cells remain empty. The app retains subject codes not expanded in the workbook; common codes such as MATH, ENG, SCI, SSC, AUTO and BFSI are shown with readable names.
