# Model dipetakan manual ke/dari Firestore (lihat FirestoreMappers.kt),
# sehingga tidak bergantung pada reflection. Aturan di bawah hanya pengaman.
-keep class com.koskita.app.data.model.** { *; }
-keepattributes Signature, *Annotation*
