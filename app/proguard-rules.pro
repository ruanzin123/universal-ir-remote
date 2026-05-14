# Add project specific ProGuard rules here.

# org.json — parser de IR codes
-keep class org.json.** { *; }
# ConsumerIrManager — não ofuscar a API de hardware IR
-keep class android.hardware.ConsumerIrManager { *; }
