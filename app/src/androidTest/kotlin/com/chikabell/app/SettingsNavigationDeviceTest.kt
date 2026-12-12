package com.chikabell.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsNavigationDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<UiAccessibilityPreviewActivity>()

    @Test fun backupIsReachableFromSettingsWithoutScrollingPastPermissions() {
        compose.onNodeWithContentDescription("設定").performClick()
        compose.onNodeWithText("データ管理").assertIsDisplayed().performClick()
        compose.onNodeWithText("バックアップを保存（JSON）").assertIsDisplayed()
        compose.onNodeWithText("JSON・CSVから追加").assertIsDisplayed()
        compose.onNodeWithText("権限と端末設定").assertDoesNotExist()
        compose.onNodeWithContentDescription("戻る").performClick()
        compose.onNodeWithText("データ管理").assertIsDisplayed()
    }

    @Test fun notificationAndDeviceStatusHaveSeparateScreens() {
        compose.onNodeWithContentDescription("設定").performClick()
        compose.onNodeWithText("通知").performClick()
        compose.onNodeWithText("通知テンプレ").assertIsDisplayed()
        compose.onNodeWithText("テスト通知").assertIsDisplayed()
        compose.onNodeWithText("権限と端末設定").assertDoesNotExist()
        compose.onNodeWithContentDescription("戻る").performClick()
        compose.onNodeWithText("動作状態と権限").performClick()
        compose.onNodeWithText("権限と端末設定").assertIsDisplayed()
        compose.onNodeWithText("テスト通知").assertDoesNotExist()
        compose.onNodeWithContentDescription("戻る").performClick()
        compose.onNodeWithText("データ管理").assertIsDisplayed()
    }
}
