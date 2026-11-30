# ===== MainActivity.smali এর onCreate এ এই এক লাইন বসান =====
# (invoke-super লাইনের ঠিক নিচে, অথবা setContentView এর নিচে)

    invoke-static {p0}, Lcom/tk/dialog/ModDialog;->show(Landroid/app/Activity;)V

# ===== উদাহরণ =====
# .method protected onCreate(Landroid/os/Bundle;)V
#     .locals 1
#
#     invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V
#
#     invoke-static {p0}, Lcom/tk/dialog/ModDialog;->show(Landroid/app/Activity;)V   <-- এই লাইন
#
#     const v0, 0x7f0b001c
#     invoke-virtual {p0, v0}, Lcom/tk/dialog/MainActivity;->setContentView(I)V
#     ...
# .end method
#
# নোট: ক্লাসের package বদলালে (com.tk.dialog) এই লাইনেও সেই পাথ বদলাতে হবে।
