; GameLog NSIS Installer
; Build via:  .\build-installer.ps1  (from the project root)
; Requires: NSIS 3.x  (https://nsis.sourceforge.io)
;
; build-installer.ps1 stages the JAR and application.properties
; into this folder before running makensis.

Unicode True

!define APP_NAME      "GameLog"
!define APP_VERSION   "0.1.0"
!define JAR_NAME      "GameLog-0.1.0.jar"
!define TASK_NAME     "GameLog"
!define INSTALL_DIR   "$LOCALAPPDATA\GameLog"
!define REG_KEY       "Software\Microsoft\Windows\CurrentVersion\Uninstall\GameLog"
!define PUBLISHER     "funburak"
!define DASHBOARD_URL "http://localhost:8080"

; ── MUI2 ─────────────────────────────────────────────────────────────────────
!include "MUI2.nsh"
!include "LogicLib.nsh"

!define MUI_ABORTWARNING
!define MUI_WELCOMEPAGE_TITLE "Welcome to GameLog Setup"
!define MUI_WELCOMEPAGE_TEXT  "This wizard will install GameLog ${APP_VERSION} on your computer.$\r$\n$\r$\nGameLog runs silently in the background and tracks your gaming time.$\r$\nOpen http://localhost:8080 to browse your stats.$\r$\n$\r$\nClick Next to continue."
!define MUI_FINISHPAGE_RUN            "$WINDIR\explorer.exe"
!define MUI_FINISHPAGE_RUN_PARAMETERS "${DASHBOARD_URL}"
!define MUI_FINISHPAGE_RUN_TEXT       "Open dashboard in browser"

!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH

!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES

!insertmacro MUI_LANGUAGE "English"

; ── Metadata ─────────────────────────────────────────────────────────────────
Name              "${APP_NAME} ${APP_VERSION}"
OutFile           "..\GameLog-Setup.exe"
InstallDir        "${INSTALL_DIR}"
RequestExecutionLevel user
ShowInstDetails   show
ShowUninstDetails show

; ── Install section ──────────────────────────────────────────────────────────
Section "GameLog" SecMain
    SectionIn RO

    ; ── 1. Java check ────────────────────────────────────────────────────────
    ; Read JAVA_HOME first; fall back to "java" on PATH.
    ; Use cmd /C to avoid PowerShell stderr-as-ErrorRecord issues.
    DetailPrint "Checking Java..."
    ReadEnvStr $R0 "JAVA_HOME"
    StrCpy $R2 "java"                        ; default: rely on PATH
    ${If} $R0 != ""
        IfFileExists "$R0\bin\java.exe" 0 +2
            StrCpy $R2 "$R0\bin\java"        ; use JAVA_HOME if present
    ${EndIf}

    nsExec::ExecToStack '"$SYSDIR\cmd.exe" /C "$R2" -version 2>&1'
    Pop $R0  ; exit code — 0 means java ran successfully
    Pop $R1  ; output (version string)

    ${If} $R0 != 0
        MessageBox MB_ICONSTOP|MB_OK "Java was not found on this computer.$\r$\n$\r$\nGameLog requires Java 17 or newer.$\r$\nDownload it from https://adoptium.net and re-run this installer."
        Abort
    ${EndIf}
    DetailPrint "Java found. OK"

    ; ── 2. Stop any running instance ─────────────────────────────────────────
    DetailPrint "Stopping any running GameLog instance..."
    nsExec::Exec 'schtasks /End /TN "${TASK_NAME}"'
    Sleep 2000

    ; ── 3. Copy files ─────────────────────────────────────────────────────────
    DetailPrint "Installing files..."
    SetOutPath "${INSTALL_DIR}"
    File "${JAR_NAME}"
    File "application.properties"

    ; ── 4. Register scheduled task ───────────────────────────────────────────
    DetailPrint "Registering startup task..."
    nsExec::ExecToLog 'schtasks /Create /F /TN "${TASK_NAME}" /TR "javaw.exe -jar \"${INSTALL_DIR}\${JAR_NAME}\" --logging.file.name=\"${INSTALL_DIR}\gamelog.log\"" /SC ONLOGON /RL HIGHEST /DELAY 0000:10'

    ; ── 5. Start Menu shortcuts ──────────────────────────────────────────────
    CreateDirectory "$SMPROGRAMS\${APP_NAME}"
    CreateShortcut "$SMPROGRAMS\${APP_NAME}\Open Dashboard.lnk" "$WINDIR\explorer.exe" "${DASHBOARD_URL}" "" 0
    CreateShortcut "$SMPROGRAMS\${APP_NAME}\Uninstall ${APP_NAME}.lnk" "${INSTALL_DIR}\uninstall.exe" "" "" 0

    ; ── 6. Uninstall registry entries ────────────────────────────────────────
    WriteRegStr   HKCU "${REG_KEY}" "DisplayName"     "${APP_NAME}"
    WriteRegStr   HKCU "${REG_KEY}" "DisplayVersion"  "${APP_VERSION}"
    WriteRegStr   HKCU "${REG_KEY}" "Publisher"       "${PUBLISHER}"
    WriteRegStr   HKCU "${REG_KEY}" "InstallLocation" "${INSTALL_DIR}"
    WriteRegStr   HKCU "${REG_KEY}" "UninstallString" '"${INSTALL_DIR}\uninstall.exe"'
    WriteRegDWORD HKCU "${REG_KEY}" "NoModify"        1
    WriteRegDWORD HKCU "${REG_KEY}" "NoRepair"        1
    WriteUninstaller "${INSTALL_DIR}\uninstall.exe"

    ; ── 7. Start the app ─────────────────────────────────────────────────────
    DetailPrint "Starting GameLog..."
    nsExec::Exec 'schtasks /Run /TN "${TASK_NAME}"'

SectionEnd

; ── Uninstall section ─────────────────────────────────────────────────────────
Section "Uninstall"

    nsExec::Exec 'schtasks /End /TN "${TASK_NAME}"'
    Sleep 1500
    nsExec::Exec 'schtasks /Delete /TN "${TASK_NAME}" /F'

    ; Remove app files but keep gamelog.db (user data)
    Delete "${INSTALL_DIR}\${JAR_NAME}"
    Delete "${INSTALL_DIR}\application.properties"
    Delete "${INSTALL_DIR}\gamelog.log"
    Delete "${INSTALL_DIR}\uninstall.exe"
    RMDir  "${INSTALL_DIR}"

    Delete "$SMPROGRAMS\${APP_NAME}\Open Dashboard.lnk"
    Delete "$SMPROGRAMS\${APP_NAME}\Uninstall ${APP_NAME}.lnk"
    RMDir  "$SMPROGRAMS\${APP_NAME}"

    DeleteRegKey HKCU "${REG_KEY}"

    MessageBox MB_ICONINFORMATION|MB_OK "GameLog has been uninstalled.$\r$\n$\r$\nYour data file (gamelog.db) was kept at:$\r$\n${INSTALL_DIR}$\r$\n$\r$\nDelete it manually if you no longer need your play history."

SectionEnd
