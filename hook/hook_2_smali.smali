# হুক ২: Main Activity এর onCreate এ, "invoke-super ...->onCreate" লাইনের ঠিক নিচে বসান
const-string v0, "https://raw.githubusercontent.com/আপনি/রিপো/main/config.json"
invoke-static {p0, v0}, Lcom/mrtk/core/TKCore;->mrtk(Landroid/app/Activity;Ljava/lang/String;)V

# সতর্কতা: ওই মেথডে ".locals 0" থাকলে সেটা ".locals 1" করতে হবে, নইলে অ্যাপ ক্র্যাশ করবে।
# উদাহরণ:
# .method protected onCreate(Landroid/os/Bundle;)V
#     .locals 1
#     invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V
#     const-string v0, "https://.../config.json"
#     invoke-static {p0, v0}, Lcom/mrtk/core/TKCore;->mrtk(Landroid/app/Activity;Ljava/lang/String;)V
#     ... বাকি কোড আগের মতো ...
