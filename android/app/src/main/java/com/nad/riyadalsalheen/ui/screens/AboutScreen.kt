package com.nad.riyadalsalheen.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.nad.riyadalsalheen.R
import com.nad.riyadalsalheen.ui.components.MAX_TEXT_WIDTH
import com.nad.riyadalsalheen.ui.components.TitleBar
import com.nad.riyadalsalheen.ui.theme.NotoNaskhFontFamily

private const val EMAIL = "1992please@gmail.com"
private const val GITHUB = "https://github.com/1992please/riyad-alsalheen"

@Composable
fun AboutScreen(versionName: String, onBackPressed: () -> Unit) {
    val context = LocalContext.current
    val emailSubject = stringResource(R.string.about_email_subject)
    val emailPicker = stringResource(R.string.about_email_app_picker_title)

    Scaffold(
        topBar = { TitleBar(stringResource(R.string.common_about_app), onBackPressed) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = MAX_TEXT_WIDTH).padding(horizontal = 20.dp)) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.calligraphy),
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.CenterHorizontally).size(150.dp),
                    tint = MaterialTheme.colorScheme.primary
                )

                Heading(R.string.about_the_book)
                Body(stringResource(R.string.about_the_book_text))
                Heading(R.string.about_the_author)
                Body(stringResource(R.string.about_the_author_text))
                Heading(R.string.about_sources)
                Body(buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(stringResource(R.string.about_sources_commentary))
                    }
                    append(" " + stringResource(R.string.about_sources_text))
                })

                Heading(R.string.about_contact_developer)
                Link(R.drawable.ic_mail_24, R.string.about_send_email) {
                    val email = Intent(Intent.ACTION_SENDTO, "mailto:$EMAIL".toUri())
                        .putExtra(Intent.EXTRA_SUBJECT, emailSubject)
                    context.startActivity(Intent.createChooser(email, emailPicker))
                }
                Link(R.drawable.ic_code_24, R.string.about_github_project) {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, GITHUB.toUri()))
                    } catch (_: ActivityNotFoundException) {   // no browser, or it is turned off
                        Toast.makeText(context, R.string.about_no_app_for_link, Toast.LENGTH_LONG).show()
                    }
                }

                Text(
                    // 0–9, as Play shows the version
                    text = stringResource(R.string.common_version, versionName),
                    modifier = Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Body(
                    stringResource(R.string.about_footer_may_allah_benefit) + "\n" +
                            stringResource(R.string.about_footer_teach_us_dua),
                    TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun Heading(title: Int) {
    HorizontalDivider(Modifier.padding(top = 20.dp, bottom = 12.dp))
    Text(
        text = stringResource(title),
        modifier = Modifier.padding(bottom = 4.dp).semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun Body(text: String, align: TextAlign = TextAlign.Start) = Body(AnnotatedString(text), align)

@Composable
private fun Body(text: AnnotatedString, align: TextAlign = TextAlign.Start) = Text(
    text = text,
    modifier = Modifier.fillMaxWidth(),
    fontFamily = NotoNaskhFontFamily,
    fontSize = 18.sp,
    lineHeight = 35.sp,
    textAlign = align
)

@Composable
private fun Link(icon: Int, label: Int, onClick: () -> Unit) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 52.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Icon(ImageVector.vectorResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.width(12.dp))
    Text(stringResource(label), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
}
