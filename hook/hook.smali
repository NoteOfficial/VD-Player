# ===== MainActivity.smali এর onCreate এ এই এক লাইন বসান =====
# (invoke-super লাইনের ঠিক নিচে)

    invoke-static {p0}, Lcom/tk/updatedialog/UpdateDialog;->show(Landroid/app/Activity;)V

# ===== উদাহরণ =====
# .method protected onCreate(Landroid/os/Bundle;)V
#     .locals 1
#
#     invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V
#
#     invoke-static {p0}, Lcom/tk/updatedialog/UpdateDialog;->show(Landroid/app/Activity;)V   <-- এই লাইন
#
#     ...
# .end method
#
# নোট: এই ডায়ালগের ক্লাসের নাম UpdateDialog, package com.tk.updatedialog।
# আগের ModDialog এর সাথে মিশবে না, দুটো একই APK তে একসাথেও থাকতে পারে।
