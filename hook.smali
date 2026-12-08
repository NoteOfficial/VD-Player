# ============================================================
# logwar hook (শুধু এক লাইন)
# MainActivity এর onCreate মেথডে, এই লাইনের ঠিক নিচে বসান:
#   invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V
# ============================================================

invoke-static {p0}, Lcom/logwar/giftbymrtk/premium/logwar;->show(Landroid/app/Activity;)V
