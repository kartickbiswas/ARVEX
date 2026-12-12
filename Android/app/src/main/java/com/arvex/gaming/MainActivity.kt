package com.arvex.gaming

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.rememberNavController
import com.arvex.gaming.navigation.ArvexAdaptiveNavigation
import com.arvex.gaming.navigation.ArvexWidthClass
import com.arvex.gaming.navigation.currentArvexCompactHeight
import com.arvex.gaming.navigation.currentArvexWidthClass
import com.arvex.gaming.ui.theme.ARVEXTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            // The app is dark-only, so the system bars always need light icons. The default
            // SystemBarStyle.auto would switch to dark icons whenever the system theme is light.
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            ARVEXTheme {
                ArvexRoot()
            }
        }
    }
}

/**
 * Hosts the single application navigation controller.
 *
 * The controller is created once here and handed to [ArvexAdaptiveNavigation], which owns the only
 * `Scaffold`, the one navigation presentation and the only `NavHost`. A width-class change therefore
 * changes the presentation only: the controller, the graph and the back stack stay in place.
 */
@Composable
fun ArvexRoot(
    modifier: Modifier = Modifier,
    widthClass: ArvexWidthClass = currentArvexWidthClass(),
    compactHeight: Boolean = currentArvexCompactHeight(),
) {
    val navController = rememberNavController()
    ArvexAdaptiveNavigation(
        navController = navController,
        modifier = modifier,
        widthClass = widthClass,
        compactHeight = compactHeight,
    )
}

@Preview(showBackground = true)
@Composable
fun ArvexRootPreview() {
    ARVEXTheme {
        ArvexRoot()
    }
}
