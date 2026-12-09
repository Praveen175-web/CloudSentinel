
let currentProjects = [];

document.addEventListener("DOMContentLoaded", function () {
    loadUserData();
});

// --------------------------------------------------
// USER DETAILS
// --------------------------------------------------

async function loadUserData() {
    const token = localStorage.getItem("cloudsentinelToken");

    if (!token) {
        window.location.href = "/";
        return;
    }

    try {
        const response = await fetch("/api/user", {
            headers: { "Authorization": "Bearer " + token }
        });

        if (response.status === 401 || response.status === 403) {
            logout();
            return;
        }

        if (!response.ok) {
            throw new Error("Could not load user details.");
        }

        const user = await response.json();

        document.getElementById("userName").textContent =
            user.name || "User";
        document.getElementById("userEmail").textContent =
            user.email || "";
        document.getElementById("userInitial").textContent =
            (user.name || "U").charAt(0).toUpperCase();

        await loadProjects();

    } catch (error) {
        console.error("User loading error:", error);
        showMessage("projectsContainer",
            "Could not load your account. Check the backend and refresh.");
    }
}

// --------------------------------------------------
// LOAD AND DISPLAY PROJECTS
// --------------------------------------------------

async function loadProjects() {
    const token = localStorage.getItem("cloudsentinelToken");

    try {
        const response = await fetch("/projects/my", {
            headers: { "Authorization": "Bearer " + token }
        });

        if (response.status === 401 || response.status === 403) {
            logout();
            return;
        }

        if (!response.ok) {
            throw new Error("Could not load projects.");
        }

        const projects = await response.json();
        currentProjects = Array.isArray(projects) ? projects : [];

        displayProjects(currentProjects);

    } catch (error) {
        console.error("Project loading error:", error);
        showMessage("projectsContainer",
            "Could not load projects. Check the backend and database.");
    }
}

function displayProjects(projects) {
    const container = document.getElementById("projectsContainer");

    if (!container) return;

    container.replaceChildren();

    if (!projects || projects.length === 0) {
        const empty = document.createElement("div");
        empty.className = "empty-state";

        const heading = document.createElement("h3");
        heading.textContent = "No projects connected";

        const paragraph = document.createElement("p");
        paragraph.textContent =
            "Connect a GitHub project to start security scanning.";

        const button = createButton(
            "empty-state-button",
            "Connect your first project",
            connectProject
        );

        empty.append(heading, paragraph, button);
        container.appendChild(empty);
        return;
    }

    projects.forEach(function (project) {
        const card = document.createElement("div");
        card.className = "project-card";

        const content = document.createElement("div");
        content.className = "project-card-content";

        const heading = document.createElement("h3");
        heading.textContent = project.name || "Unnamed project";

        const url = document.createElement("p");
        url.textContent = project.githubUrl || "No GitHub URL";

        const actions = document.createElement("div");
        actions.className = "project-actions";

        actions.append(
            createButton("secondary-button", "Check GitHub",
                function () {
                    checkGitHubRepository(project.githubUrl);
                }),
            createButton("primary-button", "Run Secret Scan",
                function () {
                    scanGitHubProject(project.id);
                }),
            createButton("primary-button", "Run Dependency Scan",
                function () {
                    scanDependencies(project.id);
                }),
            createButton("secondary-button", "View Dependency History",
                function () {
                    loadDependencyHistory(project.id, project.name);
                })
        );

        const githubInfo = document.createElement("div");
        githubInfo.id = "github-info-" + project.id;
        githubInfo.className = "github-info";

        const secretResult = document.createElement("div");
        secretResult.id = "scan-result-" + project.id;
        secretResult.className = "scan-result";

        const dependencyResult = document.createElement("div");
        dependencyResult.id = "dependency-result-" + project.id;
        dependencyResult.className = "scan-result";

        content.append(
            heading, url, actions, githubInfo,
            secretResult, dependencyResult
        );

        card.appendChild(content);
        container.appendChild(card);
    });
}

function createButton(className, text, action) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = className;
    button.textContent = text;
    button.addEventListener("click", action);
    return button;
}

// --------------------------------------------------
// CONNECT A PROJECT
// --------------------------------------------------

async function connectProject() {
    const projectName = prompt("Enter project name:");

    if (!projectName || !projectName.trim()) return;

    const githubUrl = prompt("Enter GitHub repository URL:");

    if (!githubUrl || !extractGitHubRepository(githubUrl)) {
        alert("Enter a valid GitHub repository URL.");
        return;
    }

    const token = localStorage.getItem("cloudsentinelToken");

    if (!token) {
        logout();
        return;
    }

    try {
        const response = await fetch("/projects", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "Authorization": "Bearer " + token
            },
            body: JSON.stringify({
                name: projectName.trim(),
                githubUrl: githubUrl.trim()
            })
        });

        if (response.status === 401 || response.status === 403) {
            logout();
            return;
        }

        if (!response.ok) {
            throw new Error(await response.text() ||
                "Project creation failed.");
        }

        await loadProjects();
        alert("Project connected successfully.");

    } catch (error) {
        console.error("Project connection error:", error);
        alert("Could not connect the project: " + error.message);
    }
}

// --------------------------------------------------
// GITHUB REPOSITORY INFORMATION
// --------------------------------------------------

async function checkGitHubRepository(githubUrl) {
    const repository = extractGitHubRepository(githubUrl);

    if (!repository) {
        alert("Invalid GitHub repository URL.");
        return;
    }

    const token = localStorage.getItem("cloudsentinelToken");

    if (!token) {
        logout();
        return;
    }

    try {
        const query =
            "?owner=" + encodeURIComponent(repository.owner) +
            "&repository=" + encodeURIComponent(repository.repository);

        const response = await fetch("/github/repository" + query, {
            headers: { "Authorization": "Bearer " + token }
        });

        if (response.status === 401 || response.status === 403) {
            logout();
            return;
        }

        if (!response.ok) {
            throw new Error(await response.text() ||
                "GitHub request failed.");
        }

        displayGitHubInformation(githubUrl, await response.json());

    } catch (error) {
        console.error("GitHub error:", error);
        alert("Could not retrieve repository information. Check backend logs.");
    }
}

function displayGitHubInformation(githubUrl, data) {
    const project = currentProjects.find(function (item) {
        return item.githubUrl === githubUrl;
    });

    if (!project) return;

    const info = document.getElementById("github-info-" + project.id);
    if (!info) return;

    info.replaceChildren();

    const details = document.createElement("div");
    details.className = "github-details";

    addDetail(details, "Repository", data.name || "Unknown");
    addDetail(details, "Stars", data.stargazers_count ?? 0);
    addDetail(details, "Forks", data.forks_count ?? 0);
    addDetail(details, "Default branch", data.default_branch || "Unknown");

    info.appendChild(details);
}

function addDetail(container, label, value) {
    const row = document.createElement("p");
    const strong = document.createElement("strong");

    strong.textContent = label + ": ";
    row.append(strong, document.createTextNode(String(value)));
    container.appendChild(row);
}

// --------------------------------------------------
// SECRET SCAN
// --------------------------------------------------

async function scanGitHubProject(projectId) {
    const project = currentProjects.find(function (item) {
        return String(item.id) === String(projectId);
    });

    if (!project) {
        alert("Project could not be found.");
        return;
    }

    const resultElement = document.getElementById("scan-result-" + projectId);
    if (!resultElement) return;

    resultElement.textContent = "Running secret scan...";

    const token = localStorage.getItem("cloudsentinelToken");

    if (!token) {
        logout();
        return;
    }

    try {
        const response = await fetch(
            "/security-scan/project?projectId=" +
            encodeURIComponent(projectId),
            {
                method: "POST",
                headers: { "Authorization": "Bearer " + token }
            }
        );

        if (response.status === 401 || response.status === 403) {
            logout();
            return;
        }

        if (!response.ok) {
            throw new Error(await response.text() || "Secret scan failed.");
        }

        displayScanResults(projectId, await response.json());

    } catch (error) {
        console.error("Secret scan error:", error);
        showMessage("scan-result-" + projectId,
            "Secret scan failed: " + error.message);
    }
}

function displayScanResults(projectId, findings) {
    const resultElement = document.getElementById("scan-result-" + projectId);
    if (!resultElement) return;

    const items = Array.isArray(findings) ? findings : [];

    const scanMessage = items.find(function (item) {
        return typeof item === "string" &&
            item.startsWith("Security scan completed.");
    });

    const realFindings = items.filter(function (item) {
        return !(typeof item === "string" &&
            item.startsWith("Security scan completed."));
    });

    let scannedFiles = 0;

    if (scanMessage) {
        const match = scanMessage.match(/(\d+)\s+files scanned/i);
        if (match) scannedFiles = Number(match[1]);
    }

    const report = document.createElement("div");
    report.className = "scan-report " +
        (realFindings.length === 0 ? "scan-pass" : "scan-warning");

    const heading = document.createElement("h4");
    heading.textContent = "Secret Scan: " +
        (realFindings.length === 0 ? "No findings reported" : "Findings reported");

    const summary = document.createElement("p");
    summary.textContent =
        "Files scanned: " + scannedFiles +
        " | Findings: " + realFindings.length;

    report.append(heading, summary);

    if (realFindings.length === 0) {
        const note = document.createElement("p");
        note.textContent =
            "No suspicious secrets were reported. This does not guarantee that every secret was detected.";
        report.appendChild(note);
    } else {
        const list = document.createElement("ul");

        realFindings.forEach(function (finding) {
            const item = document.createElement("li");
            item.textContent = formatValue(finding);
            list.appendChild(item);
        });

        report.appendChild(list);
    }

    resultElement.replaceChildren(report);
}

// --------------------------------------------------
// DEPENDENCY SCAN
// --------------------------------------------------

async function scanDependencies(projectId) {
    const project = currentProjects.find(function (item) {
        return String(item.id) === String(projectId);
    });

    if (!project) {
        alert("Project could not be found.");
        return;
    }

    const resultElement =
        document.getElementById("dependency-result-" + projectId);

    if (!resultElement) return;

    resultElement.textContent = "Scanning project dependencies...";

    const token = localStorage.getItem("cloudsentinelToken");

    if (!token) {
        logout();
        return;
    }

    try {
        const response = await fetch(
            "/dependency-scan/check?projectId=" +
            encodeURIComponent(projectId),
            {
                method: "POST",
                headers: { "Authorization": "Bearer " + token }
            }
        );

        if (response.status === 401 || response.status === 403) {
            logout();
            return;
        }

        const data = await readResponse(response);

        if (!response.ok) {
            throw new Error(getErrorMessage(data, response.status));
        }

        displayDependencyResults(projectId, data);
        await loadDependencyHistory(projectId, project.name, true);

    } catch (error) {
        console.error("Dependency scan error:", error);
        showMessage("dependency-result-" + projectId,
            "Dependency scan failed: " + error.message);
    }
}

function displayDependencyResults(projectId, data) {
    const resultElement =
        document.getElementById("dependency-result-" + projectId);

    if (!resultElement) return;

    const report = document.createElement("div");
    report.className = "scan-report";

    const heading = document.createElement("h4");
    heading.textContent = "Dependency Scan Results";
    report.appendChild(heading);

    const summary = document.createElement("p");
    summary.textContent = getDependencySummary(data);
    report.appendChild(summary);

    // Recognize the actual response fields returned by CloudSentinel.
    const vulnerabilities = getVulnerabilityCount(data);
    const status = getScanStatus(data, vulnerabilities);
    const dependencies = getDependencyCount(data);

    if (vulnerabilities !== null) {
        const statusHeading = document.createElement("h4");
        statusHeading.textContent = "Result: " + status;
        report.appendChild(statusHeading);

        const details = document.createElement("p");
        details.textContent =
            "Dependencies found: " +
            (dependencies === null ? "Not reported" : dependencies) +
            " | Reported vulnerabilities: " + vulnerabilities;

        report.appendChild(details);

        if (vulnerabilities === 0) {
            const note = document.createElement("p");
            note.textContent =
                "The scan reported no known vulnerabilities for the dependencies it checked. This is not a guarantee that the project is completely secure.";
            report.appendChild(note);
        } else {
            const vulnerabilityText =
                data && typeof data.vulnerabilities === "string"
                    ? data.vulnerabilities.trim()
                    : "";

            if (vulnerabilityText) {
                const list = document.createElement("ul");

                vulnerabilityText.split(/\r?\n/).filter(Boolean)
                    .forEach(function (finding) {
                        const item = document.createElement("li");
                        item.textContent = finding;
                        list.appendChild(item);
                    });

                report.appendChild(list);
            }
        }

        resultElement.replaceChildren(report);
        return;
    }

    // Fallback for APIs that return a list of findings.
    const findings = extractFindingList(data);

    if (findings.length > 0) {
        const title = document.createElement("h4");
        title.textContent = "Reported findings";
        report.appendChild(title);

        const list = document.createElement("ul");

        findings.forEach(function (finding) {
            const item = document.createElement("li");
            item.textContent = formatValue(finding);
            list.appendChild(item);
        });

        report.appendChild(list);
    } else {
        const note = document.createElement("p");
        note.textContent =
            "The backend did not return a recognized vulnerability count or findings list.";
        report.appendChild(note);

        const details = document.createElement("details");
        const summaryElement = document.createElement("summary");
        summaryElement.textContent = "View raw response";

        const pre = document.createElement("pre");
        pre.textContent = formatValue(data);

        details.append(summaryElement, pre);
        report.appendChild(details);
    }

    resultElement.replaceChildren(report);
}

function getVulnerabilityCount(data) {
    if (!data || typeof data !== "object") return null;

    const keys = [
        "vulnerabilitiesFound",
        "vulnerabilityCount",
        "totalVulnerabilities",
        "findingCount"
    ];

    for (const key of keys) {
        if (data[key] !== undefined && data[key] !== null) {
            const count = Number(data[key]);
            if (Number.isFinite(count)) return count;
        }
    }

    // A history-style response may use a vulnerabilities text field.
    if (typeof data.vulnerabilities === "string" &&
        data.status !== undefined) {
        return data.vulnerabilities.trim() ? null : 0;
    }

    return null;
}

function getDependencyCount(data) {
    if (!data || typeof data !== "object") return null;

    const keys = [
        "dependenciesFound",
        "dependencyCount",
        "totalDependencies",
        "dependenciesScanned",
        "scannedDependencies"
    ];

    for (const key of keys) {
        if (data[key] !== undefined && data[key] !== null) {
            const count = Number(data[key]);
            if (Number.isFinite(count)) return count;
        }
    }

    return null;
}

function getScanStatus(data, vulnerabilities) {
    const backendStatus = data && data.status
        ? String(data.status).toUpperCase()
        : "";

    if (backendStatus === "ERROR" || backendStatus === "FAILED") {
        return "ERROR";
    }

    if (backendStatus === "WARNING" || vulnerabilities > 0) {
        return "WARNING";
    }

    if (backendStatus === "PASS" || vulnerabilities === 0) {
        return "PASS";
    }

    return "REVIEW";
}

function getDependencySummary(data) {
    if (Array.isArray(data)) {
        return "The backend returned " + data.length + " result item(s).";
    }

    if (!data || typeof data !== "object") {
        return formatValue(data);
    }

    const parts = [];

    const dependencies = getDependencyCount(data);
    const vulnerabilities = getVulnerabilityCount(data);

    if (dependencies !== null) {
        parts.push("Dependencies: " + dependencies);
    }

    if (vulnerabilities !== null) {
        parts.push("Reported vulnerabilities: " + vulnerabilities);
    }

    ["status", "message", "summary"].forEach(function (key) {
        if (data[key] !== undefined && data[key] !== null) {
            parts.push(String(data[key]));
        }
    });

    return parts.length > 0
        ? parts.join(" | ")
        : "Scan request completed. Review the scan details below.";
}

function extractFindingList(data) {
    if (Array.isArray(data)) return data;
    if (!data || typeof data !== "object") return [];

    const keys = [
        "findings", "vulnerabilities", "results", "dependencies", "issues"
    ];

    for (const key of keys) {
        if (Array.isArray(data[key])) return data[key];
    }

    return [];
}

// --------------------------------------------------
// DEPENDENCY SCAN HISTORY
// --------------------------------------------------

async function loadDependencyHistory(projectId, projectName, quiet) {
    const container = document.getElementById("dependencyHistoryContainer");
    if (!container) return;

    const token = localStorage.getItem("cloudsentinelToken");

    if (!token) {
        logout();
        return;
    }

    if (!quiet) {
        container.textContent = "Loading dependency scan history...";
    }

    try {
        const response = await fetch(
            "/dependency-scan/history?projectId=" +
            encodeURIComponent(projectId),
            {
                headers: { "Authorization": "Bearer " + token }
            }
        );

        if (response.status === 401 || response.status === 403) {
            logout();
            return;
        }

        const data = await readResponse(response);

        if (!response.ok) {
            throw new Error(getErrorMessage(data, response.status));
        }

        displayDependencyHistory(data, projectName);

    } catch (error) {
        console.error("Dependency history error:", error);

        if (!quiet) {
            showMessage("dependencyHistoryContainer",
                "Could not load dependency history: " + error.message);
        }
    }
}

function displayDependencyHistory(data, projectName) {
    const container = document.getElementById("dependencyHistoryContainer");
    if (!container) return;

    container.replaceChildren();

    const heading = document.createElement("h3");
    heading.textContent = "History: " + (projectName || "Selected project");
    container.appendChild(heading);

    let records = [];

    if (Array.isArray(data)) {
        records = data;
    } else if (data && typeof data === "object") {
        if (Array.isArray(data.history)) records = data.history;
        else if (Array.isArray(data.records)) records = data.records;
        else if (Array.isArray(data.content)) records = data.content;
        else if (Array.isArray(data.scans)) records = data.scans;
    }

    if (records.length === 0) {
        const paragraph = document.createElement("p");
        paragraph.textContent =
            "No saved scan records were returned for this project.";
        container.appendChild(paragraph);

        if (!Array.isArray(data) && data && typeof data === "object") {
            const details = document.createElement("details");
            const summary = document.createElement("summary");
            summary.textContent = "View backend response";

            const pre = document.createElement("pre");
            pre.textContent = formatValue(data);

            details.append(summary, pre);
            container.appendChild(details);
        }

        return;
    }

    const list = document.createElement("div");
    list.className = "history-list";

    records.forEach(function (record, index) {
        const item = document.createElement("div");
        item.className = "history-item";

        const title = document.createElement("h4");
        title.textContent = "Scan record " + (index + 1);

        const status = record && record.status
            ? String(record.status).toUpperCase()
            : "UNKNOWN";

        const statusLine = document.createElement("p");
        statusLine.textContent =
            "Status: " + status +
            " | Dependencies: " + (record.dependenciesFound ?? "Not reported") +
            " | Vulnerabilities: " +
            (record.vulnerabilitiesFound ?? "Not reported");

        const details = document.createElement("pre");
        details.textContent = formatValue(record);

        item.append(title, statusLine, details);
        list.appendChild(item);
    });

    container.appendChild(list);
}

// --------------------------------------------------
// TOP-LEVEL SCAN BUTTON
// --------------------------------------------------

function startScan() {
    if (currentProjects.length === 0) {
        alert("Connect a GitHub project first.");
        return;
    }

    scanGitHubProject(currentProjects[0].id);
}

// --------------------------------------------------
// HELPERS
// --------------------------------------------------

async function readResponse(response) {
    const text = await response.text();

    if (!text) return null;

    try {
        return JSON.parse(text);
    } catch (error) {
        return text;
    }
}

function getErrorMessage(data, status) {
    if (typeof data === "string" && data.trim()) {
        return data;
    }

    if (data && typeof data === "object") {
        return data.message || data.error ||
            "Request failed with HTTP status " + status + ".";
    }

    return "Request failed with HTTP status " + status + ".";
}

function formatValue(value) {
    if (typeof value === "string") return value;

    try {
        return JSON.stringify(value, null, 2);
    } catch (error) {
        return String(value);
    }
}

function showMessage(elementId, message) {
    const element = document.getElementById(elementId);

    if (!element) {
        console.error(message);
        return;
    }

    const paragraph = document.createElement("p");
    paragraph.textContent = message;
    element.replaceChildren(paragraph);
}

function extractGitHubRepository(githubUrl) {
    try {
        const url = new URL(githubUrl);

        if (url.hostname.toLowerCase() !== "github.com") {
            return null;
        }

        const parts = url.pathname.split("/").filter(Boolean);

        if (parts.length < 2) return null;

        const owner = parts[0];
        const repository = parts[1].replace(/\.git$/i, "");

        if (!owner || !repository) return null;

        return { owner: owner, repository: repository };

    } catch (error) {
        return null;
    }
}

function logout() {
    localStorage.removeItem("cloudsentinelToken");
    window.location.href = "/";
}
