#define UNICODE
#define _UNICODE
#define WIN32_LEAN_AND_MEAN

#include <windows.h>
#include <tlhelp32.h>
#include <shellapi.h>
#include <shlobj.h>

#include <algorithm>
#include <cstdint>
#include <cstdio>
#include <filesystem>
#include <fstream>
#include <set>
#include <sstream>
#include <string>
#include <vector>

namespace fs = std::filesystem;

#define IDR_PAYLOAD_JAR 101

static std::wstring toLower(std::wstring s) {
    for (auto& ch : s) {
        if (ch >= L'A' && ch <= L'Z') ch = static_cast<wchar_t>(ch - L'A' + L'a');
    }
    return s;
}

static std::wstring getEnvVar(const wchar_t* name) {
    DWORD len = GetEnvironmentVariableW(name, nullptr, 0);
    if (len == 0) return L"";
    std::wstring val(len, L'\0');
    DWORD written = GetEnvironmentVariableW(name, val.data(), len);
    if (written == 0) return L"";
    val.resize(written);
    return val;
}

static uint64_t fnv1a64(const uint8_t* data, size_t len) {
    uint64_t h = 14695981039346656037ULL;
    for (size_t i = 0; i < len; ++i) {
        h ^= data[i];
        h *= 1099511628211ULL;
    }
    return h;
}

struct JavaProbe {
    bool ok = false;
    int majorVersion = 0;
    bool hasAttach = false;
};

static JavaProbe probeJavaExe(const fs::path& javaExe) {
    JavaProbe res;
    std::error_code ec;
    if (!fs::is_regular_file(javaExe, ec)) return res;

    SECURITY_ATTRIBUTES sa{};
    sa.nLength = sizeof(sa);
    sa.bInheritHandle = TRUE;

    HANDLE hRead = nullptr, hWrite = nullptr;
    if (!CreatePipe(&hRead, &hWrite, &sa, 0)) return res;
    SetHandleInformation(hRead, HANDLE_FLAG_INHERIT, 0);

    STARTUPINFOW si{};
    si.cb = sizeof(si);
    si.dwFlags = STARTF_USESTDHANDLES | STARTF_USESHOWWINDOW;
    si.wShowWindow = SW_HIDE;
    si.hStdOutput = hWrite;
    si.hStdError = hWrite;

    std::wstring cmd = L"\"" + javaExe.wstring() + L"\" --list-modules";
    PROCESS_INFORMATION pi{};
    BOOL created = CreateProcessW(
        nullptr,
        cmd.data(),
        nullptr,
        nullptr,
        TRUE,
        CREATE_NO_WINDOW,
        nullptr,
        nullptr,
        &si,
        &pi
    );
    CloseHandle(hWrite);

    if (!created) {
        CloseHandle(hRead);
        return res;
    }

    std::string out;
    char buf[4096];
    DWORD bytesRead = 0;
    while (ReadFile(hRead, buf, sizeof(buf), &bytesRead, nullptr) && bytesRead > 0) {
        out.append(buf, bytesRead);
    }
    CloseHandle(hRead);
    WaitForSingleObject(pi.hProcess, 4000);
    DWORD exitCode = 1;
    GetExitCodeProcess(pi.hProcess, &exitCode);
    CloseHandle(pi.hThread);
    CloseHandle(pi.hProcess);

    if (exitCode != 0 || out.empty()) return res;

    // Parse java.base@21.0.x -> majorVersion
    size_t pos = out.find("java.base@");
    if (pos != std::string::npos) {
        pos += 10;
        int maj = 0;
        while (pos < out.size() && out[pos] >= '0' && out[pos] <= '9') {
            maj = maj * 10 + (out[pos] - '0');
            ++pos;
        }
        res.majorVersion = maj;
    }
    res.hasAttach = (out.find("jdk.attach") != std::string::npos);
    res.ok = (res.majorVersion >= 21 && res.hasAttach);
    return res;
}

static void addCandidate(std::vector<fs::path>& list, std::set<std::wstring>& seen, const fs::path& javaExe) {
    std::error_code ec;
    if (!fs::is_regular_file(javaExe, ec)) return;
    fs::path canonical = fs::weakly_canonical(javaExe, ec);
    if (ec) canonical = javaExe;
    std::wstring key = toLower(canonical.wstring());
    if (seen.insert(key).second) {
        list.push_back(canonical);
    }
}

static void scanJdkParentDir(std::vector<fs::path>& list, std::set<std::wstring>& seen, const fs::path& parent) {
    std::error_code ec;
    if (!fs::is_directory(parent, ec)) return;
    for (const auto& entry : fs::directory_iterator(parent, ec)) {
        if (!entry.is_directory(ec)) continue;
        addCandidate(list, seen, entry.path() / L"bin" / L"java.exe");
        // One level deeper for layouts like vendor/version/bin/java.exe
        std::error_code ec2;
        for (const auto& sub : fs::directory_iterator(entry.path(), ec2)) {
            if (sub.is_directory(ec2)) {
                addCandidate(list, seen, sub.path() / L"bin" / L"java.exe");
            }
        }
    }
}

static void scanRegistryJavaHomes(std::vector<fs::path>& list, std::set<std::wstring>& seen, const wchar_t* subKey, const wchar_t* valueName) {
    HKEY hRoot = nullptr;
    if (RegOpenKeyExW(HKEY_LOCAL_MACHINE, subKey, 0, KEY_READ | KEY_WOW64_64KEY, &hRoot) != ERROR_SUCCESS) {
        return;
    }
    DWORD idx = 0;
    wchar_t nameBuf[256];
    DWORD nameLen = 256;
    while (RegEnumKeyExW(hRoot, idx++, nameBuf, &nameLen, nullptr, nullptr, nullptr, nullptr) == ERROR_SUCCESS) {
        HKEY hVer = nullptr;
        if (RegOpenKeyExW(hRoot, nameBuf, 0, KEY_READ | KEY_WOW64_64KEY, &hVer) == ERROR_SUCCESS) {
            wchar_t pathBuf[1024];
            DWORD pathBytes = sizeof(pathBuf);
            DWORD type = 0;
            if (RegQueryValueExW(hVer, valueName, nullptr, &type, reinterpret_cast<LPBYTE>(pathBuf), &pathBytes) == ERROR_SUCCESS
                && (type == REG_SZ || type == REG_EXPAND_SZ)) {
                addCandidate(list, seen, fs::path(pathBuf) / L"bin" / L"java.exe");
            }
            // Eclipse Adoptium nests under <ver>\hotspot\MSI -> Path
            HKEY hMsi = nullptr;
            if (RegOpenKeyExW(hVer, L"hotspot\\MSI", 0, KEY_READ | KEY_WOW64_64KEY, &hMsi) == ERROR_SUCCESS) {
                pathBytes = sizeof(pathBuf);
                if (RegQueryValueExW(hMsi, L"Path", nullptr, &type, reinterpret_cast<LPBYTE>(pathBuf), &pathBytes) == ERROR_SUCCESS
                    && (type == REG_SZ || type == REG_EXPAND_SZ)) {
                    addCandidate(list, seen, fs::path(pathBuf) / L"bin" / L"java.exe");
                }
                RegCloseKey(hMsi);
            }
            RegCloseKey(hVer);
        }
        nameLen = 256;
    }
    RegCloseKey(hRoot);
}

static void scanRunningJavaProcesses(std::vector<fs::path>& list, std::set<std::wstring>& seen) {
    HANDLE snap = CreateToolhelp32Snapshot(TH32CS_SNAPPROCESS, 0);
    if (snap == INVALID_HANDLE_VALUE) return;
    PROCESSENTRY32W pe{};
    pe.dwSize = sizeof(pe);
    if (Process32FirstW(snap, &pe)) {
        do {
            std::wstring exe = toLower(pe.szExeFile);
            if (exe == L"java.exe" || exe == L"javaw.exe") {
                HANDLE hProc = OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION, FALSE, pe.th32ProcessID);
                if (hProc) {
                    wchar_t imgBuf[1024];
                    DWORD imgLen = 1024;
                    if (QueryFullProcessImageNameW(hProc, 0, imgBuf, &imgLen)) {
                        fs::path imgPath(imgBuf);
                        addCandidate(list, seen, imgPath.parent_path() / L"java.exe");
                    }
                    CloseHandle(hProc);
                }
            }
        } while (Process32NextW(snap, &pe));
    }
    CloseHandle(snap);
}

static fs::path findBestJdk21(std::wstring& diagOut) {
    std::vector<fs::path> candidates;
    std::set<std::wstring> seen;

    // 1. JAVA_HOME
    std::wstring javaHome = getEnvVar(L"JAVA_HOME");
    if (!javaHome.empty()) {
        addCandidate(candidates, seen, fs::path(javaHome) / L"bin" / L"java.exe");
    }

    // 2. PATH entries
    std::wstring pathEnv = getEnvVar(L"PATH");
    if (!pathEnv.empty()) {
        std::wstringstream ss(pathEnv);
        std::wstring dir;
        while (std::getline(ss, dir, L';')) {
            if (!dir.empty()) {
                addCandidate(candidates, seen, fs::path(dir) / L"java.exe");
            }
        }
    }

    // 3. Gradle managed JDKs + common Windows JDK install roots
    std::wstring userProfile = getEnvVar(L"USERPROFILE");
    if (!userProfile.empty()) {
        scanJdkParentDir(candidates, seen, fs::path(userProfile) / L".gradle" / L"jdks");
        scanJdkParentDir(candidates, seen, fs::path(userProfile) / L".jdks");
    }
    std::wstring localAppData = getEnvVar(L"LOCALAPPDATA");
    if (!localAppData.empty()) {
        scanJdkParentDir(candidates, seen, fs::path(localAppData) / L"Programs");
    }
    std::wstring progFiles = getEnvVar(L"ProgramFiles");
    if (!progFiles.empty()) {
        for (const wchar_t* sub : {L"Eclipse Adoptium", L"Java", L"Zulu", L"Microsoft", L"BellSoft", L"Amazon Corretto", L"Semeru", L"SapMachine"}) {
            scanJdkParentDir(candidates, seen, fs::path(progFiles) / sub);
        }
    }

    // 4. Registry JDK registrations
    scanRegistryJavaHomes(candidates, seen, L"SOFTWARE\\JavaSoft\\JDK", L"JavaHome");
    scanRegistryJavaHomes(candidates, seen, L"SOFTWARE\\Eclipse Adoptium\\JDK", L"Path");
    scanRegistryJavaHomes(candidates, seen, L"SOFTWARE\\Azul Systems\\Zulu", L"InstallationPath");

    // 5. Running Java processes (e.g., launcher-managed JDK 21 running Minecraft)
    scanRunningJavaProcesses(candidates, seen);

    std::wstringstream diag;
    for (const auto& c : candidates) {
        JavaProbe p = probeJavaExe(c);
        if (p.ok) {
            return c;
        }
        if (p.majorVersion > 0) {
            diag << L"  - " << c.wstring() << L" (Java " << p.majorVersion
                 << (p.hasAttach ? L", 含 jdk.attach" : L", 缺少 jdk.attach") << L")\n";
        }
    }
    diagOut = diag.str();
    return {};
}

static fs::path extractEmbeddedJar(std::wstring& errOut) {
    HMODULE hMod = GetModuleHandleW(nullptr);
    HRSRC hRes = FindResourceW(hMod, MAKEINTRESOURCEW(IDR_PAYLOAD_JAR), RT_RCDATA);
    if (!hRes) {
        errOut = L"未在可执行文件中找到内嵌的 Southside-Launcher.jar 资源。";
        return {};
    }
    DWORD size = SizeofResource(hMod, hRes);
    HGLOBAL hMem = LoadResource(hMod, hRes);
    if (!hMem || size == 0) {
        errOut = L"读取内嵌 Southside-Launcher.jar 资源失败。";
        return {};
    }
    const auto* bytes = static_cast<const uint8_t*>(LockResource(hMem));
    if (!bytes) {
        errOut = L"锁定内嵌资源内存失败。";
        return {};
    }

    std::wstring baseDir = getEnvVar(L"LOCALAPPDATA");
    if (baseDir.empty()) baseDir = getEnvVar(L"TEMP");
    fs::path outDir = fs::path(baseDir) / L"Southside";
    std::error_code ec;
    fs::create_directories(outDir, ec);

    uint64_t hash = fnv1a64(bytes, size);
    char hashStr[64];
    std::snprintf(hashStr, sizeof(hashStr), "%016llx-%lu", static_cast<unsigned long long>(hash), static_cast<unsigned long>(size));

    fs::path jarPath = outDir / L"Southside-Launcher.jar";
    fs::path hashPath = outDir / L"Southside-Launcher.hash";

    // Skip rewrite if identical cached JAR already exists
    if (fs::is_regular_file(jarPath, ec) && fs::is_regular_file(hashPath, ec)) {
        std::ifstream hf(hashPath);
        std::string existingHash;
        std::getline(hf, existingHash);
        if (existingHash == hashStr && fs::file_size(jarPath, ec) == size) {
            return jarPath;
        }
    }

    // Try writing canonical path; if locked by an attached Minecraft JVM, use a PID-unique file
    auto tryWrite = [&](const fs::path& dst) -> bool {
        std::ofstream ofs(dst, std::ios::binary | std::ios::trunc);
        if (!ofs.is_open()) return false;
        ofs.write(reinterpret_cast<const char*>(bytes), static_cast<std::streamsize>(size));
        ofs.flush();
        return ofs.good();
    };

    if (tryWrite(jarPath)) {
        std::ofstream hf(hashPath, std::ios::trunc);
        if (hf.is_open()) hf << hashStr;
        return jarPath;
    }

    fs::path fallback = outDir / (L"Southside-Launcher-" + std::to_wstring(GetCurrentProcessId()) + L".jar");
    if (tryWrite(fallback)) {
        return fallback;
    }

    errOut = L"无法写入缓存 JAR 文件到: " + outDir.wstring();
    return {};
}

static std::wstring quoteArg(const std::wstring& arg) {
    if (arg.find_first_of(L" \t\"") == std::wstring::npos && !arg.empty()) {
        return arg;
    }
    std::wstring out = L"\"";
    for (wchar_t ch : arg) {
        if (ch == L'"') out += L"\\\"";
        else out += ch;
    }
    out += L"\"";
    return out;
}

int WINAPI wWinMain(HINSTANCE, HINSTANCE, PWSTR, int) {
    int argc = 0;
    LPWSTR* argv = CommandLineToArgvW(GetCommandLineW(), &argc);

    bool cliMode = false;
    std::vector<std::wstring> forwardArgs;
    for (int i = 1; i < argc; ++i) {
        std::wstring a = argv[i];
        forwardArgs.push_back(a);
        if (a == L"--list" || a == L"-l" || a == L"--auto" || a == L"--pid" || a == L"-p" || a == L"--help" || a == L"-h") {
            cliMode = true;
        }
    }
    if (argv) LocalFree(argv);

    if (cliMode) {
        if (AttachConsole(ATTACH_PARENT_PROCESS)) {
            FILE* fp = nullptr;
            freopen_s(&fp, "CONOUT$", "w", stdout);
            freopen_s(&fp, "CONOUT$", "w", stderr);
        }
    }

    std::wstring javaDiag;
    fs::path javaExe = findBestJdk21(javaDiag);
    if (javaExe.empty()) {
        std::wstring msg = L"未找到可用的 JDK 21+（需包含 jdk.attach 模块）。\n\n"
                           L"请安装 Eclipse Temurin JDK 21（或配置 JAVA_HOME 指向 JDK 21 目录）后重试。\n";
        if (!javaDiag.empty()) {
            msg += L"\n已检测到的不兼容 Java：\n" + javaDiag;
        }
        if (cliMode) {
            fwprintf(stderr, L"%ls\n", msg.c_str());
        } else {
            MessageBoxW(nullptr, msg.c_str(), L"Southside Launcher — 需要 JDK 21", MB_OK | MB_ICONERROR);
        }
        return 1;
    }

    std::wstring extractErr;
    fs::path jarPath = extractEmbeddedJar(extractErr);
    if (jarPath.empty()) {
        if (cliMode) {
            fwprintf(stderr, L"%ls\n", extractErr.c_str());
        } else {
            MessageBoxW(nullptr, extractErr.c_str(), L"Southside Launcher 错误", MB_OK | MB_ICONERROR);
        }
        return 1;
    }

    fs::path launchExe = javaExe;
    if (!cliMode) {
        fs::path javawExe = javaExe.parent_path() / L"javaw.exe";
        std::error_code ec;
        if (fs::is_regular_file(javawExe, ec)) {
            launchExe = javawExe;
        }
    }

    std::wstring cmd = quoteArg(launchExe.wstring()) + L" -jar " + quoteArg(jarPath.wstring());
    if (forwardArgs.empty()) {
        cmd += L" --gui";
    } else {
        for (const auto& a : forwardArgs) {
            cmd += L" " + quoteArg(a);
        }
    }

    STARTUPINFOW si{};
    si.cb = sizeof(si);
    si.dwFlags = STARTF_USESHOWWINDOW;
    si.wShowWindow = SW_SHOWNORMAL;

    PROCESS_INFORMATION pi{};
    DWORD createFlags = cliMode ? 0 : 0;
    BOOL ok = CreateProcessW(
        nullptr,
        cmd.data(),
        nullptr,
        nullptr,
        cliMode ? TRUE : FALSE,
        createFlags,
        nullptr,
        nullptr,
        &si,
        &pi
    );

    if (!ok) {
        DWORD err = GetLastError();
        std::wstring msg = L"启动 Java 进程失败 (Error " + std::to_wstring(err) + L"):\n" + cmd;
        if (cliMode) {
            fwprintf(stderr, L"%ls\n", msg.c_str());
        } else {
            MessageBoxW(nullptr, msg.c_str(), L"Southside Launcher 错误", MB_OK | MB_ICONERROR);
        }
        return 1;
    }

    DWORD exitCode = 0;
    if (cliMode) {
        WaitForSingleObject(pi.hProcess, INFINITE);
        GetExitCodeProcess(pi.hProcess, &exitCode);
    }
    CloseHandle(pi.hThread);
    CloseHandle(pi.hProcess);
    return static_cast<int>(exitCode);
}
