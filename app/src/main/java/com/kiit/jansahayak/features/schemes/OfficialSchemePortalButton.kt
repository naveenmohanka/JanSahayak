@Composable
fun OfficialSchemePortalButton(isHindi: Boolean) {
    val context = androidx.compose.ui.platform.LocalContext.current
    OutlinedButton(
        onClick = {
            val portal = android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse("https://www.myscheme.gov.in/search")
            )
            context.startActivity(portal)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            if (isHindi) "आधिकारिक myScheme पोर्टल पर और योजनाएँ खोजें"
            else "Explore more schemes on the official myScheme portal"
        )
    }
}
