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
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.view.children
import androidx.core.view.isVisible
import com.jakewharton.rxbinding2.view.clicks
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.base.QkController
import dev.octoshrimpy.quik.common.util.QkActivityResultContracts
import dev.octoshrimpy.quik.common.util.extensions.getLabel
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint
import dev.octoshrimpy.quik.common.util.extensions.setNegativeButton
import dev.octoshrimpy.quik.common.util.extensions.setPositiveButton
import dev.octoshrimpy.quik.common.util.extensions.setShowing
import dev.octoshrimpy.quik.common.util.extensions.setTint
import androidx.core.content.ContextCompat
import androidx.core.widget.TextViewCompat
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.common.widget.PreferenceView
import dev.octoshrimpy.quik.injection.appComponent
import dev.octoshrimpy.quik.repository.BackupRepository
import dev.octoshrimpy.quik.databinding.BackupControllerBinding
import dev.octoshrimpy.quik.util.textColorOnAccent
import io.reactivex.Observable
import io.reactivex.subjects.PublishSubject
import io.reactivex.subjects.Subject
import javax.inject.Inject

class BackupController : QkController<BackupControllerBinding, BackupView, BackupState, BackupPresenter>(), BackupView {

    @Inject override lateinit var presenter: BackupPresenter

    private val selectFolderCancelSubject: Subject<Unit> = PublishSubject.create()
    private val selectFolderConfirmSubject: Subject<Unit> = PublishSubject.create()

    private val restoreErrorConfirmSubject: Subject<Unit> = PublishSubject.create()

    private val confirmRestoreCancelSubject: Subject<Unit> = PublishSubject.create()
    private val confirmRestoreConfirmSubject: Subject<Unit> = PublishSubject.create()

    private val stopRestoreConfirmSubject: Subject<Unit> = PublishSubject.create()
    private val stopRestoreCancelSubject: Subject<Unit> = PublishSubject.create()

    private val documentTreeSelectedSubject: Subject<Uri> = PublishSubject.create()
    private val documentSelectedSubject: Subject<Uri> = PublishSubject.create()

    private val stopRestoreDialog by lazy {
        AlertDialog.Builder(activity!!)
                .setTitle(R.string.backup_restore_stop_title)
                .setMessage(R.string.backup_restore_stop_message)
                .setPositiveButton(R.string.button_stop, stopRestoreConfirmSubject)
                .setNegativeButton(R.string.button_cancel, stopRestoreCancelSubject)
                .setCancelable(false)
                .create()
    }

    private val selectLocationRationaleDialog by lazy {
        AlertDialog.Builder(activity!!)
                .setTitle(R.string.backup_select_location_rationale_title)
                .setMessage(R.string.backup_select_location_rationale_message)
                .setPositiveButton(R.string.button_continue, selectFolderConfirmSubject)
                .setNegativeButton(R.string.button_cancel, selectFolderCancelSubject)
                .setCancelable(false)
                .create()
    }

    private val selectedBackupErrorDialog by lazy {
        AlertDialog.Builder(activity!!)
                .setTitle(R.string.backup_selected_backup_error_title)
                .setMessage(R.string.backup_selected_backup_error_message)
                .setPositiveButton(R.string.button_continue, restoreErrorConfirmSubject)
                .setCancelable(false)
                .create()
    }

    private val selectedBackupDetailsDialog by lazy {
        AlertDialog.Builder(activity!!)
                .setTitle(R.string.backup_selected_backup_details_title)
                .setPositiveButton(R.string.backup_restore_title, confirmRestoreConfirmSubject)
                .setNegativeButton(R.string.button_cancel, confirmRestoreCancelSubject)
                .setCancelable(false)
                .create()
    }

    private lateinit var openDirectory: ActivityResultLauncher<Uri?>
    private lateinit var openDocument: ActivityResultLauncher<QkActivityResultContracts.OpenDocumentParams>

    init {
        appComponent.inject(this)
    }

    override fun inflateBinding(inflater: LayoutInflater, container: ViewGroup): BackupControllerBinding =
        BackupControllerBinding.inflate(inflater, container, false)

    override fun onContextAvailable(context: Context) {
        // Init activity result contracts
        openDirectory = themedActivity!!
            .registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
                uri?.let(documentTreeSelectedSubject::onNext)
            }

        openDocument = themedActivity!!
            .registerForActivityResult(QkActivityResultContracts.OpenDocument()) { uri ->
                uri?.let(documentSelectedSubject::onNext)
            }
    }

    override fun onAttach(view: View) {
        super.onAttach(view)
        presenter.bindIntents(this)
        setTitle(R.string.backup_title)
        showBackButton(true)
    }

    override fun onViewCreated() {
        super.onViewCreated()

        themedActivity?.colors?.theme()?.let { theme ->
            binding.progressBar.indeterminateTintList = ColorStateList.valueOf(theme.theme)
            binding.progressBar.progressTintList = ColorStateList.valueOf(theme.theme)
            binding.fab.setBackgroundTint(theme.theme)
            val onAccent = textColorOnAccent(theme.theme)
            binding.fabIcon.setTint(onAccent)
            binding.fabLabel.setTextColor(onAccent)
        }

        // Make the list titles bold
        binding.linearLayout.children
            .mapNotNull { it as? PreferenceView }
            .map { it.titleView }
            .forEach { it.setTypeface(it.typeface, Typeface.BOLD) }
    }

    override fun render(state: BackupState) {
        binding.location.summary = state.backupFolderLabel
        binding.lastBackup.text = state.lastBackupLabel
        binding.lastBackup.isVisible = state.lastBackupLabel.isNotEmpty()

        when {
            state.backupProgress is BackupRepository.Progress.Failed -> {
                binding.progressIcon.setImageResource(R.drawable.qd_upload)
                binding.progressTitle.setText(R.string.backup_failed_title)
                binding.progressSummary.text = state.backupProgress.getLabel(activity!!)
                TextViewCompat.setTextAppearance(binding.progressSummary, R.style.TextSecondary)
                binding.progressSummary.isVisible = binding.progressSummary.text.isNotEmpty()
                binding.progressCancel.isVisible = false
                binding.progressBar.isVisible = false
                binding.progressActions.isVisible = true
                binding.progress.isVisible = true
                binding.fab.isVisible = false
                activity?.let { act ->
                    binding.progressIcon.setTint(ContextCompat.getColor(act, R.color.accent))
                    binding.progressTitle.setTextColor(ContextCompat.getColor(act, R.color.accent))
                }
            }

            state.restoreProgress is BackupRepository.Progress.Failed -> {
                binding.progressIcon.setImageResource(R.drawable.qd_download)
                binding.progressTitle.setText(R.string.backup_restoring)
                binding.progressSummary.text = state.restoreProgress.getLabel(activity!!)
                binding.progressSummary.isVisible = true
                binding.progressCancel.isVisible = false
                binding.progressBar.isVisible = false
                binding.progressActions.isVisible = false
                binding.progress.isVisible = true
                binding.fab.isVisible = true
            }

            state.backupProgress.running -> {
                binding.progressActions.isVisible = false
                binding.progressIcon.setImageResource(R.drawable.qd_upload)
                activity?.let { act ->
                    binding.progressTitle.setTextColor(
                        act.resolveThemeColor(android.R.attr.textColorPrimary)
                    )
                }
                TextViewCompat.setTextAppearance(binding.progressSummary, R.style.TextStamp)
                binding.progressTitle.setText(R.string.backup_backing_up)
                binding.progressSummary.text = state.backupProgress.getLabel(activity!!)
                binding.progressSummary.isVisible = binding.progressSummary.text.isNotEmpty()
                binding.progressCancel.isVisible = false
                val running = (state.backupProgress as? BackupRepository.Progress.Running)
                binding.progressBar.isVisible =
                    state.backupProgress.indeterminate || (running?.max ?: 0) > 0
                binding.progressBar.isIndeterminate = state.backupProgress.indeterminate
                binding.progressBar.max = running?.max ?: 0
                binding.progressBar.progress = running?.count ?: 0
                binding.progress.isVisible = true
                binding.fab.isVisible = false
            }

            state.restoreProgress.running -> {
                binding.progressActions.isVisible = false
                binding.progressIcon.setImageResource(R.drawable.qd_download)
                TextViewCompat.setTextAppearance(binding.progressSummary, R.style.TextStamp)
                binding.progressTitle.setText(R.string.backup_restoring)
                binding.progressSummary.text = state.restoreProgress.getLabel(activity!!)
                binding.progressSummary.isVisible = binding.progressSummary.text.isNotEmpty()
                binding.progressCancel.isVisible = true
                val running = (state.restoreProgress as? BackupRepository.Progress.Running)
                binding.progressBar.isVisible =
                    state.restoreProgress.indeterminate || (running?.max ?: 0) > 0
                binding.progressBar.isIndeterminate = state.restoreProgress.indeterminate
                binding.progressBar.max = running?.max ?: 0
                binding.progressBar.progress = running?.count ?: 0
                binding.progress.isVisible = true
                binding.fab.isVisible = false
            }

            state.backupProgress is BackupRepository.Progress.Finished ||
                state.restoreProgress is BackupRepository.Progress.Finished -> {
                TextViewCompat.setTextAppearance(binding.progressSummary, R.style.TextStamp)
                val isRestore = state.restoreProgress is BackupRepository.Progress.Finished
                binding.progressIcon.setImageResource(
                    if (isRestore) R.drawable.qd_download else R.drawable.qd_upload
                )
                binding.progressTitle.setText(
                    if (isRestore) R.string.backup_restoring else R.string.backup_backing_up
                )
                val progress = if (isRestore) state.restoreProgress else state.backupProgress
                binding.progressSummary.text = progress.getLabel(activity!!)
                binding.progressSummary.isVisible = binding.progressSummary.text.isNotEmpty()
                binding.progressCancel.isVisible = false
                binding.progressBar.isVisible = false
                binding.progressActions.isVisible = false
                binding.progress.isVisible = true
                binding.fab.isVisible = !isRestore
            }

            else -> {
                binding.progress.isVisible = false
                binding.progressActions.isVisible = false
                binding.fab.isVisible = true
            }
        }

        selectLocationRationaleDialog.setShowing(state.showLocationRationale)

        selectedBackupErrorDialog.setShowing(state.showSelectedBackupError)

        selectedBackupDetailsDialog.setMessage(state.selectedBackupDetails)
        selectedBackupDetailsDialog.setShowing(state.selectedBackupDetails != null)

        stopRestoreDialog.setShowing(state.showStopRestoreDialog)
    }

    override fun setBackupLocationClicks(): Observable<*> = binding.location.clicks()

    override fun restoreClicks(): Observable<*> = binding.restore.clicks()

    override fun locationRationaleConfirmClicks(): Observable<*> = selectFolderConfirmSubject

    override fun locationRationaleCancelClicks(): Observable<*> = selectFolderCancelSubject

    override fun selectedBackupErrorClicks(): Observable<*> = restoreErrorConfirmSubject

    override fun confirmRestoreBackupConfirmClicks(): Observable<*> = confirmRestoreConfirmSubject

    override fun confirmRestoreBackupCancelClicks(): Observable<*> = confirmRestoreCancelSubject

    override fun stopRestoreClicks(): Observable<*> = binding.progressCancel.clicks()

    override fun stopRestoreConfirmed(): Observable<*> = stopRestoreConfirmSubject

    override fun stopRestoreCancel(): Observable<*> = stopRestoreCancelSubject

    override fun backupRetryClicks(): Observable<*> = binding.progressRetry.clicks()

    override fun backupChangeFolderClicks(): Observable<*> = binding.progressChangeFolder.clicks()

    override fun backupClicks(): Observable<*> = binding.fab.clicks()

    override fun documentTreeSelected(): Observable<Uri> = documentTreeSelectedSubject

    override fun documentSelected(): Observable<Uri> = documentSelectedSubject

    override fun selectFolder(initialUri: Uri) {
        openDirectory.launch(initialUri)
    }

    override fun selectFile(initialUri: Uri) {
        openDocument.launch(QkActivityResultContracts.OpenDocumentParams(
                mimeTypes = listOf("application/json", "application/octet-stream"),
                initialUri = initialUri))
    }

}
