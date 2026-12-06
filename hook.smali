# ============================================================
# timertkD hook (শুধু এক লাইন)
# MainActivity এর onCreate মেথডে, এই লাইনের ঠিক নিচে বসান:
#   invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V
# (অ্যাপের সুপার ক্লাস অন্য হলে, super onCreate এর লাইনের নিচে বসান)
# ============================================================

invoke-static {p0}, Lcom/tk/timertkd/TimerTkD;->show(Landroid/app/Activity;)V
