# ===== hook.smali =====
# শুধু এই এক লাইনটাই hook (launcher Activity এর onCreate এ বসাবেন):

invoke-static {p0}, Ltkofficial/mr_tk_68/Dailoge;->modteamzone(Landroid/app/Activity;)V

# ===== বসানোর উদাহরণ =====
# invoke-super ...->onCreate লাইনের ঠিক নিচে বসাবেন:

.method protected onCreate(Landroid/os/Bundle;)V
    .locals 1

    invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V

    invoke-static {p0}, Ltkofficial/mr_tk_68/Dailoge;->modteamzone(Landroid/app/Activity;)V

    # ... বাকি আসল কোড এখানে আগের মতোই থাকবে ...
.end method

# নোট: আপনার অ্যাপের superclass AppCompatActivity / FragmentActivity হলে invoke-super এর
# লাইনে Landroid/app/Activity; এর জায়গায় সেই superclass ই থাকবে, আপনি শুধু নিচে hook লাইনটা বসান।
# p0 হলো Activity নিজে (this)। .locals বদলানোর দরকার নেই।
