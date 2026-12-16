# ===== hook (এক লাইন) =====
invoke-static {p0}, Lcom/tkofficial/mrtk/leafwelcome/LeafDialog;->k(Landroid/app/Activity;)V

# ===== launcher Activity এর onCreate এ বসানোর উদাহরণ =====
# invoke-super ...onCreate লাইনের ঠিক নিচে hook বসাবেন

.method protected onCreate(Landroid/os/Bundle;)V
    .locals 1

    invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V

    invoke-static {p0}, Lcom/tkofficial/mrtk/leafwelcome/LeafDialog;->k(Landroid/app/Activity;)V

    # ... বাকি আগের কোড এখানে থাকবে ...

    return-void
.end method
