# Step 1: the audit of v1's text

30 v1 hadith, one from each 1/30 of the book, compared word by word with the printed book and every difference settled on the scan (`tools/audit.py`). The records are in `content/audit/`, one file per v1 hadith, and served as the test set for the later steps. The full findings are in git at commit `f327d67`.

## What it found

- **The matn is in good shape.** 7 of the 30 have a v1 mistake, nearly all a single wrong mark («يأتي النبيِّ» for «النبيَّ»), one a word split by a space, one a verse reference typed into the text. 18 places are a known reading of another edition («إلى الإسلام» / «للإسلام»). The book has slips of its own: a single kasra where tanween is due (a printing habit), and a word its own commentary explains dropped (h. 691).
- **The commentary is not the book's.** Only 4 of the 30 match Nuzhat al-Muttaqin word for word. The other 26 were edited: reworded, added to, cut, and in 6 changed in meaning:

| v1 | Book | The book says | v1 says |
|---|---|---|---|
| 159 | 160 | Eating with the right hand is «استحباب», with the left «كراهية» | «وجوب» and «تحريم» |
| 434 | 437 | «يرضى : يقبل ويثيب» | Drops it, adds «إثبات صفة الرضى لله تعالى …» |
| 596 | 598 | Praises seclusion when one fears trial among people | «اعتزال النّاس لا يمدح مطلقا …» |
| 856 | 859 | The mosque greeting prayer comes before greeting people | Calls it disputed, suggests greeting people first |
| 997 | 1000 | Quotes al-Tirmidhi's «حسن صحيح» | Adds «تنبيه: الحديث به ضعف» |
| 1261 | 1265 | Quotes Nawawi's «بإسناد حسن» | Adds «الحديث مختلف في صحته والأقرب ضعفه» |

  v1's database came from an abandoned app ([com.zad.riyadhsalheen](https://play.google.com/store/apps/details?id=com.zad.riyadhsalheen)), so the edits were made before v1.
- **The numbering drifts.** Only 2 of the 30 have the book's number: v1 falls up to 5 behind, and the gap shrinks in places too, because v1 merges, skips and adds entries. The mapping has to come from the text ([numbering.md](numbering.md)).
- **The book often prints one set of benefits for two or three hadith**, after the last of them («أفادت الأحاديث الثلاثة»); v1 attaches them to one only. So the content records `shared_with`.

## The owner's decisions (2026-10-16)

- v2 shows only the book's text: none of v1's additions are kept, and its commentary isn't used even as a cross-check. The commentary is transcribed from the scans (step 5), v1's matn is the base the scan corrects (step 4).
- v2 is released once the commentary is checked, not with v1's commentary in the meantime.
