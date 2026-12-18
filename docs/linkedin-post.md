# LinkedIn post: SafeCampus DUT

Attach `site/og.png` as the post image, or just paste the text: LinkedIn shows the live site's
preview card from the link.

---

🚨 What if getting help on campus took one tap?

For my PBDV301 mobile development project at the Durban University of Technology, I built **SafeCampus DUT**, a native Android app that helps students and staff stay safe on campus and get help fast.

📱 What it does
• 🔴 Panic button: hold SOS (or shake your phone) and Protection Services gets your GPS location, while your emergency contacts get an SMS with a map link
• 🔔 Live campus alerts for lockdowns, fires, crime and protests, filtered to your campus and location
• 📝 Incident reporting with photos and GPS, anonymously if you choose. The app suggests the category and severity as you type
• 🚶 Safe Walk: set a timer for your walk home; if you don't check in, help is alerted automatically
• 💬 Chat with Security, plus one-tap calls to DUT Security, SAPS 10111, 10177 and the GBV Command Centre
• 🛡️ A console for security officers: live SOS requests, report management, alert broadcasts and incident analytics

🇿🇦 Made for South Africa: real DUT Protection Services numbers for all seven campuses in Durban and Pietermaritzburg, plus guidance for load-shedding, taxi ranks and campus protests.

⚙️ How it's built
• Kotlin + Jetpack Compose (Material 3)
• Room (SQLite) relational database with 7 linked tables
• On-device machine learning: a Naive Bayes text classifier and TF-IDF safety assistant, so no data leaves the phone
• WorkManager, GPS and notifications for background alerts
• Automated tests and a CI pipeline that builds and publishes the APK on every push
• Agile Scrum: product backlog, user stories and five sprints

👉 Use it live in your browser: https://adheelkhan2-prog.github.io/campus-security-alert/app/
📱 Project page and Android APK: https://adheelkhan2-prog.github.io/campus-security-alert/
💻 Code: https://github.com/adheelkhan2-prog/campus-security-alert

Demo logins (or just tap Student / Officer on the sign-in screen):
Student: student@safecampus.demo / Student@123
Security officer: officer@safecampus.demo / Officer@123

I'd love your feedback! 🙌

#AndroidDevelopment #Kotlin #JetpackCompose #MobileDevelopment #MachineLearning #CampusSafety #DUT #SouthAfrica #SoftwareEngineering #StudentProject

---

## Add it to your profile

**Featured section (always visible on your profile)**
1. On your profile, click **Add profile section → Recommended → Add featured**, or **＋** on an existing Featured section.
2. Choose **Add a link** and paste `https://adheelkhan2-prog.github.io/campus-security-alert/app/`.
3. Title: `SafeCampus DUT: Campus Security Alert App`.
   Description: `Try it live in your browser: a campus safety app for DUT with live alerts, a GPS panic button, incident reporting and a security console. Native Android app built with Kotlin, Jetpack Compose, Room and on-device ML.`
   If you already added the old link (`…/campus-security-alert/`), click the pencil on the Featured section, open the item and replace the link.
4. Once the post is up, you can also feature the post itself: **⋯ on the post → Feature on top of profile**.

**Projects section**
1. **Add profile section → Recommended → Add projects**.
2. Name: `SafeCampus DUT: Campus Security Alert App`.
3. Description: the first two lines of the post plus the "How it's built" bullets.
4. Skills: Kotlin, Android Development, Jetpack Compose, SQLite, Machine Learning.
5. Associated with: Durban University of Technology. Project URL: the live link above.
