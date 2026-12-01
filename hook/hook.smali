# ===== MainActivity.smali এর onCreate এ এই এক লাইন বসান =====
# (invoke-super লাইনের ঠিক নিচে)

    invoke-static {p0}, Lcom/premium/tkofficial/appactivity;->init(Landroid/app/Activity;)V

# ===== উদাহরণ =====
# .method protected onCreate(Landroid/os/Bundle;)V
#     .locals 1
#
#     invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V
#
#     invoke-static {p0}, Lcom/premium/tkofficial/appactivity;->init(Landroid/app/Activity;)V   <-- এই লাইন
#
#     ...
# .end method
