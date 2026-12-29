# ===================================================================
# TKxFreeApk — WELCOME DIALOG HOOK (winter)
# ===================================================================
#
# হুবহু এই এক লাইন বসাতে হবে (প্যাকেজ: com.tkxfreeapk.winte, ক্লাস/মেথড: winter):
#
#     invoke-static {p0}, Lcom/tkxfreeapk/winte/winter;->winter(Landroid/app/Activity;)V
#
# -------------------------------------------------------------------
# কোথায় বসাবেন (MT Manager দিয়ে আপনার launcher Activity এর
# onCreate(Landroid/os/Bundle;)V মেথডে, invoke-super ...onCreate এর
# ঠিক নিচে):
# -------------------------------------------------------------------
#
# .method protected onCreate(Landroid/os/Bundle;)V
#     .locals 1
#
#     invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V
#
#     # vvvvvvvvvvvvvvvvvvvvv এই লাইনটা বসান vvvvvvvvvvvvvvvvvvvvv
#     invoke-static {p0}, Lcom/tkxfreeapk/winte/winter;->winter(Landroid/app/Activity;)V
#     # ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^
#
#     # ... (এর নিচে setContentView ইত্যাদি আগে যা ছিল তাই থাকবে) ...
#
#     return-void
# .end method
#
# -------------------------------------------------------------------
# নিয়ম:
# -------------------------------------------------------------------
# ১. p0 মানে এখানে "this" (বর্তমান Activity), তাই invoke-super লাইনের
#    নিচে যেকোনো জায়গায় বসালেই চলবে — তবে সবচেয়ে উপরে বসালে ডায়ালগ
#    সবচেয়ে আগে দেখা যাবে।
# ২. শুধুমাত্র launcher/main Activity তে একবার বসান। একাধিক Activity
#    তে বসালে একাধিকবার ট্রিগার হওয়ার চেষ্টা হবে (তবে কোডেই
#    shownThisProcess ও MAX_SHOW নিয়ন্ত্রণ করে, তাই সমস্যা হবে না)।
# ৩. এই hook লাইনটা smali এডিটর থেকে মুছে ফেললে ডায়ালগ আর দেখাবে না
#    (এটাই এই প্রজেক্টের একমাত্র "সুইচ")।
