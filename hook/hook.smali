# ===== TK GIFT ওয়েলকাম ডায়ালগ hook (এই এক লাইন) =====
invoke-static {p0}, Lcom/tkofficial/mrtk/patchhunter/gift;->show(Landroid/app/Activity;)V

# ===== উদাহরণ: MainActivity এর onCreate =====
# .method protected onCreate(Landroid/os/Bundle;)V
#     .locals 1
#     invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V
#     invoke-static {p0}, Lcom/tkofficial/mrtk/patchhunter/gift;->show(Landroid/app/Activity;)V
#     ... বাকি কোড আগের মতো ...
