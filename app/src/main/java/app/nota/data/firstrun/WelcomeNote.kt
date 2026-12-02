package app.nota.data.firstrun

import java.util.Locale

/**
 * The first-run welcome note's copy — verbatim from the approved
 * copy file (`nota-first-run-copy-vetted.md`, approved by Jubayer
 * 2026-12-01; wording is settled, do not edit casually). The note
 * is created from this text by [WelcomeNoteSeeder] on a genuinely
 * fresh install only, as an ordinary note the user can edit or
 * delete like any other.
 *
 * The body is canonical rich-note HTML: one <p> per paragraph,
 * section heads as a bold-only paragraph — the same shape the
 * rich editor itself produces.
 *
 * Language: the Bengali version when the device locale is
 * Bengali, English otherwise (the vetted file carries both).
 */
object WelcomeNote {

    data class Content(val title: String, val contentHtml: String)

    /** The copy for [locale]: Bengali for a Bengali locale, English otherwise. */
    fun contentFor(locale: Locale): Content =
        if (locale.language == "bn") BENGALI else ENGLISH

    private val ENGLISH = Content(
        title = "Welcome to Nota",
        contentHtml = "<p>Nota is a notebook that lives on your phone. You don't need an account to use it, and there is no Nota server storing your writing. Everything you put here stays on your device, under your control.</p><p><strong>Keep things in order</strong></p><p>Group notes into folders, add tags, and pin the ones you use most. Swipe to archive or tidy up, and tap undo if you slip.</p><p><strong>Lock what's private</strong></p><p>Lock individual notes with a PIN, pattern, or password. They stay encrypted even in backups. You can also turn on App Lock with your fingerprint for the whole app.</p><p><strong>Back up to your own Drive</strong></p><p>Back up to your own Google Drive — you can encrypt the backup with a password only you know — or save a local copy on your phone whenever you want.</p><p><strong>Ask Nota</strong></p><p>Add your own AI API key anytime to ask questions about your notes. Answers come with citations to the exact passage, and Nota will tell you straight if the answer isn't there.</p><p><strong>Fast ways in</strong></p><p>Tap + for a new note. Long-press + for a voice note or your Today view. You can also share text straight into Nota from other apps.</p><p>This note is yours. Edit it, keep it around, or delete it whenever you like.</p>",
    )

    private val BENGALI = Content(
        title = "Nota-তে স্বাগতম",
        contentHtml = "<p>Nota আপনার ফোনেরই একটি নোটবুক। এখানে কোনো অ্যাকাউন্ট খুলতে হয় না, আর আপনার লেখা জমা রাখার মতো Nota-র কোনো সার্ভারও নেই। যা লিখবেন, সব আপনার ফোনেই থাকবে—পুরোপুরি আপনার নিয়ন্ত্রণে।</p><p><strong>সবকিছু গুছিয়ে রাখুন</strong></p><p>নোটগুলো ফোল্ডারে সাজান, ট্যাগ দিন, আর জরুরি নোটগুলো পিন করে রাখুন। সোয়াইপ করে সহজেই আর্কাইভ বা গুছিয়ে নিতে পারবেন—ভুল হলে Undo তো আছেই।</p><p><strong>ব্যক্তিগত নোট লক করুন</strong></p><p>PIN, প্যাটার্ন বা পাসওয়ার্ড দিয়ে আলাদা আলাদা নোট লক করা যায়। ব্যাকআপের ভেতরেও এগুলো এনক্রিপ্ট করা থাকে। চাইলে ফিঙ্গারপ্রিন্টসহ App Lock চালু করে পুরো অ্যাপটিই নিরাপদ রাখতে পারেন।</p><p><strong>নিজের ড্রাইভে ব্যাকআপ</strong></p><p>আপনার নিজের Google Drive-এ এনক্রিপ্ট করা ব্যাকআপ রাখুন, অথবা চাইলে ফোনেই লোকাল কপি সেভ করে নিন।</p><p><strong>Ask Nota</strong></p><p>নিজের নোট থেকে কিছু খুঁজতে চাইলে যেকোনো সময় নিজের AI API key যোগ করতে পারেন। Ask Nota সরাসরি আপনার নোট থেকেই উত্তর দেবে, ঠিক কোন অংশ থেকে পাওয়া তা দেখিয়ে—আর উত্তর না থাকলে সোজাসুজি বলে দেবে।</p><p><strong>চটজলদি শুরু করুন</strong></p><p>নতুন নোটের জন্য + চাপুন। ভয়েস নোট বা Today ভিউয়ের জন্য + চেপে ধরে রাখুন। অন্য যেকোনো অ্যাপ থেকে লেখা শেয়ার করেও সরাসরি Nota-তে আনতে পারবেন।</p><p>এই নোটটি এখন আপনার—চাইলে এডিট করুন, রেখে দিন, বা মুছে ফেলুন।</p>",
    )
}
