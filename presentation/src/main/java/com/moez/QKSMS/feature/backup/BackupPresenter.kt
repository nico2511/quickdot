/*
 * Copyright (C) 2017 Moez Bhatti <moez.bhatti@gmail.com>
 *
 * This file is part of QKSMS.
 *
 * QKSMS is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * QKSMS is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with QKSMS.  If not, see <http://www.gnu.org/licenses/>.
 */
package dev.octoshrimpy.quik.feature.backup

import android.content.Context
import com.uber.autodispose.android.lifecycle.scope
import com.uber.autodispose.autoDisposable
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.Navigator
import dev.octoshrimpy.quik.common.base.QkPresenter
import dev.octoshrimpy.quik.common.util.DateFormatter
import dev.octoshrimpy.quik.common.util.extensions.makeToast
import dev.octoshrimpy.quik.interactor.PerformBackup
import dev.octoshrimpy.quik.repository.BackupRepository
import dev.octoshrimpy.quik.util.Preferences
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.rxkotlin.plusAssign
import io.reactivex.schedulers.Schedulers
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class BackupPresenter @Inject constructor(
    private val backupRepo: BackupRepository,
    private val context: Context,
    private val dateFormatter: DateFormatter,
    private val navigator: Navigator,
    private val performBackup: PerformBackup,
    private val prefs: Preferences,
) : QkPresenter<BackupView, BackupState>(BackupState()) {

    init {
        newState { copy(lastBackupLabel = lastBackupSummary(), backupFolderLabel = folderSummary()) }

        disposables += backupRepo.getBackupProgress()
            .sample(16, TimeUnit.MILLISECONDS)
            .distinctUntilChanged()
            .subscribe { progress ->
                newState {
                    val folder = if (progress is BackupRepository.Progress.Idle) {
                        folderSummary()
                    } else backupFolderLabel
                    val last = when (progress) {
                        is BackupRepository.Progress.Finished ->
                            lastBackupSummary()
                        else -> lastBackupLabel
                    }
                    copy(backupProgress = progress, backupFolderLabel = folder, lastBackupLabel = last)
                }
            }

        disposables += backupRepo.getRestoreProgress()
            .sample(16, TimeUnit.MILLISECONDS)
            .distinctUntilChanged()
            .subscribe { progress -> newState { copy(restoreProgress = progress) } }
    }

    override fun bindIntents(view: BackupView) {
        super.bindIntents(view)

        view.setBackupLocationClicks()
            .observeOn(AndroidSchedulers.mainThread())
            .autoDisposable(view.scope())
            .subscribe { view.selectFolder(backupRepo.getBackupPathUriForPicker()) }

        view.restoreClicks()
            .withLatestFrom(
                backupRepo.getBackupProgress(),
                backupRepo.getRestoreProgress(),
            )
            { _, backupProgress, restoreProgress ->
                when {
                    backupProgress.running -> context.makeToast(R.string.backup_restore_error_backup)
                    restoreProgress.running -> context.makeToast(R.string.backup_restore_error_restore)
                    else -> view.selectFile(backupRepo.getBackupPathUriForPicker())
                }
            }
            .autoDisposable(view.scope())
            .subscribe()

        view.backupClicks()
            .autoDisposable(view.scope())
            .subscribe {
                when {
                    backupRepo.getBackupDocumentTree() == null -> newState {
                        copy(showLocationRationale = true)
                    }
                }
                performBackup.execute(Unit)
            }

        view.locationRationaleConfirmClicks()
            .doOnNext { newState { copy(showLocationRationale = false) } }
            .autoDisposable(view.scope())
            .subscribe { view.selectFolder(backupRepo.getBackupPathUriForPicker()) }

        view.locationRationaleCancelClicks()
            .doOnNext { newState { copy(showLocationRationale = false) } }
            .autoDisposable(view.scope())
            .subscribe()

        view.selectedBackupErrorClicks()
            .autoDisposable(view.scope())
            .subscribe { newState { copy(showSelectedBackupError = false) } }

        view.confirmRestoreBackupConfirmClicks()
            .doOnNext { newState { copy(selectedBackupDetails = null) } }
            .withLatestFrom(view.documentSelected()) { _, backup -> backup }
            .autoDisposable(view.scope())
            .subscribe { backup -> RestoreBackupService.start(context, backup) }

        view.confirmRestoreBackupCancelClicks()
            .doOnNext { newState { copy(selectedBackupDetails = null) } }
            .autoDisposable(view.scope())
            .subscribe()

        view.stopRestoreClicks()
            .autoDisposable(view.scope())
            .subscribe { newState { copy(showStopRestoreDialog = true) } }

        view.stopRestoreConfirmed()
            .doOnNext { newState { copy(showStopRestoreDialog = false) } }
            .autoDisposable(view.scope())
            .subscribe { backupRepo.stopRestore() }

        view.stopRestoreCancel()
            .autoDisposable(view.scope())
            .subscribe { newState { copy(showStopRestoreDialog = false) } }

        view.backupRetryClicks()
            .autoDisposable(view.scope())
            .subscribe {
                backupRepo.resetBackupProgress()
                performBackup.execute(Unit)
            }

        view.backupChangeFolderClicks()
            .autoDisposable(view.scope())
            .subscribe {
                backupRepo.resetBackupProgress()
                view.selectFolder(backupRepo.getBackupPathUriForPicker())
            }

        view.documentTreeSelected()
            .autoDisposable(view.scope())
            .subscribe { uri ->
                backupRepo.persistBackupDirectory(uri)
                newState {
                    copy(backupFolderLabel = folderSummary(), backupProgress = BackupRepository.Progress.Idle())
                }
            }

        view.documentSelected()
            .observeOn(Schedulers.io())
            .autoDisposable(view.scope())
            .subscribe { uri ->
                try {
                    val backupFile = backupRepo.parseBackup(uri)
                    val date = dateFormatter.getDetailedTimestamp(backupFile.date)
                    val details =
                        context.getString(R.string.backup_details, date, backupFile.messages)
                    newState { copy(selectedBackupDetails = details) }
                } catch (e: Exception) {
                    newState { copy(showSelectedBackupError = true) }
                }
            }
    }

    private fun folderSummary(): String {
        val tree = backupRepo.getBackupDocumentTree()
            ?: return context.getString(R.string.backup_folder_unset)
        return tree.name ?: tree.uri.lastPathSegment ?: context.getString(R.string.backup_folder_unset)
    }

    private fun lastBackupSummary(): String {
        val timestamp = prefs.lastSuccessfulBackupTime.get()
        return when {
            timestamp <= 0L -> context.getString(R.string.backup_never)
            else -> context.getString(
                R.string.backup_last_success,
                dateFormatter.getLastBackupTimestamp(timestamp)
            )
        }
    }

}