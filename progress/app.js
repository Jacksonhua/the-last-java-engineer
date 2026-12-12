const STATUS_META = {
  todo: { label: "待开始" },
  in_progress: { label: "进行中" },
  blocked: { label: "阻塞" },
  done: { label: "已完成" }
};

const state = {
  project: null,
  milestones: [],
  tasks: [],
  filters: {
    search: "",
    status: "all",
    milestone: "all",
    priority: "all"
  }
};

const elements = {};

document.addEventListener("DOMContentLoaded", init);

async function init() {
  cacheElements();
  bindEvents();

  try {
    const response = await fetch("./data/progress.json", { cache: "no-store" });

    if (!response.ok) {
      throw new Error(`JSON 请求返回 ${response.status}`);
    }

    const data = await response.json();
    validateData(data);
    prepareState(data);
    renderPage();
    document.documentElement.dataset.progressReady = "true";
  } catch (error) {
    showLoadError(error);
    document.documentElement.dataset.progressReady = "error";
  }
}

function cacheElements() {
  elements.projectName = document.querySelector("#project-name");
  elements.projectStatus = document.querySelector("#project-status");
  elements.projectSummary = document.querySelector("#project-summary");
  elements.dataStamp = document.querySelector("#data-stamp");
  elements.baselineList = document.querySelector("#baseline-list");
  elements.overallProgress = document.querySelector("#overall-progress");
  elements.overallProgressBar = document.querySelector("#overall-progress-bar");
  elements.doneCount = document.querySelector("#done-count");
  elements.activeCount = document.querySelector("#active-count");
  elements.blockedCount = document.querySelector("#blocked-count");
  elements.milestoneRail = document.querySelector("#milestone-rail");
  elements.nextTaskTitle = document.querySelector("#next-task-title");
  elements.nextTaskMeta = document.querySelector("#next-task-meta");
  elements.taskSearch = document.querySelector("#task-search");
  elements.statusFilter = document.querySelector("#status-filter");
  elements.milestoneFilter = document.querySelector("#milestone-filter");
  elements.priorityFilter = document.querySelector("#priority-filter");
  elements.clearFilters = document.querySelector("#clear-filters");
  elements.taskBody = document.querySelector("#task-body");
  elements.emptyState = document.querySelector("#empty-state");
  elements.visibleCount = document.querySelector("#visible-count");
  elements.loadError = document.querySelector("#load-error");
  elements.loadErrorMessage = document.querySelector("#load-error-message");
}

function bindEvents() {
  elements.taskSearch.addEventListener("input", (event) => {
    state.filters.search = event.target.value.trim().toLocaleLowerCase("zh-CN");
    renderTasks();
  });

  elements.statusFilter.addEventListener("change", (event) => {
    state.filters.status = event.target.value;
    renderTasks();
  });

  elements.milestoneFilter.addEventListener("change", (event) => {
    state.filters.milestone = event.target.value;
    renderMilestoneRail();
    renderTasks();
  });

  elements.priorityFilter.addEventListener("change", (event) => {
    state.filters.priority = event.target.value;
    renderTasks();
  });

  elements.clearFilters.addEventListener("click", () => {
    state.filters = {
      search: "",
      status: "all",
      milestone: "all",
      priority: "all"
    };
    elements.taskSearch.value = "";
    elements.statusFilter.value = "all";
    elements.milestoneFilter.value = "all";
    elements.priorityFilter.value = "all";
    renderMilestoneRail();
    renderTasks();
    elements.taskSearch.focus();
  });
}

function validateData(data) {
  if (!data || typeof data !== "object") {
    throw new Error("JSON 根节点必须是对象");
  }

  if (!data.project || !Array.isArray(data.milestones)) {
    throw new Error("JSON 缺少 project 或 milestones");
  }

  const taskIds = new Set();

  data.milestones.forEach((milestone) => {
    if (!milestone.id || !milestone.name || !Array.isArray(milestone.tasks)) {
      throw new Error("里程碑缺少 id、name 或 tasks");
    }

    milestone.tasks.forEach((task) => {
      if (!task.id || !task.title || !STATUS_META[task.status]) {
        throw new Error(`任务 ${task.id || "(无编号)"} 缺少有效状态或标题`);
      }

      if (taskIds.has(task.id)) {
        throw new Error(`任务编号重复：${task.id}`);
      }

      if (task.status === "blocked" && !task.note) {
        throw new Error(`阻塞任务 ${task.id} 必须提供 note`);
      }

      taskIds.add(task.id);
    });
  });
}

function prepareState(data) {
  state.project = data.project;
  state.milestones = data.milestones;
  state.tasks = data.milestones.flatMap((milestone) =>
    milestone.tasks.map((task) => ({
      ...task,
      milestoneId: milestone.id,
      milestoneName: milestone.name,
      milestoneStage: milestone.stage
    }))
  );
}

function renderPage() {
  renderProject();
  renderMetrics();
  renderMilestoneFilterOptions();
  renderMilestoneRail();
  renderNextTask();
  renderTasks();
  recordLayoutMetrics();
}

function recordLayoutMetrics() {
  requestAnimationFrame(() => {
    const root = document.documentElement;
    const viewportWidth = root.clientWidth;
    const overflowElements = Array.from(document.body.querySelectorAll("*"))
      .filter((element) => element.getBoundingClientRect().right > viewportWidth + 1)
      .slice(0, 12)
      .map((element) => {
        const className = typeof element.className === "string" ? element.className.trim().replace(/\s+/g, ".") : "";
        return className ? `${element.tagName.toLowerCase()}.${className}` : element.tagName.toLowerCase();
      });

    root.dataset.viewportWidth = String(viewportWidth);
    root.dataset.scrollWidth = String(root.scrollWidth);
    root.dataset.overflowElements = overflowElements.join("|");
  });
}

function renderProject() {
  const project = state.project;
  elements.projectName.textContent = project.name;
  elements.projectStatus.textContent = project.statusLabel || project.status || "未标注";
  elements.projectSummary.textContent = project.summary || "";
  elements.dataStamp.textContent = `DATA ${formatDate(project.updatedAt)}`;
  elements.baselineList.replaceChildren();

  (project.baseline || []).forEach((item) => {
    const wrapper = document.createElement("div");
    wrapper.className = "baseline-item";

    const term = document.createElement("dt");
    term.textContent = item.label;

    const description = document.createElement("dd");
    description.textContent = item.value;

    wrapper.append(term, description);
    elements.baselineList.append(wrapper);
  });
}

function renderMetrics() {
  const counts = countByStatus(state.tasks);
  const total = state.tasks.length;
  const percent = total === 0 ? 0 : Math.round((counts.done / total) * 100);

  elements.overallProgress.textContent = `${percent}%`;
  elements.overallProgressBar.style.width = `${percent}%`;
  elements.doneCount.textContent = String(counts.done);
  elements.activeCount.textContent = String(counts.in_progress);
  elements.blockedCount.textContent = String(counts.blocked);
}

function renderMilestoneFilterOptions() {
  state.milestones.forEach((milestone) => {
    const option = document.createElement("option");
    option.value = milestone.id;
    option.textContent = `${milestone.id} ${milestone.name}`;
    elements.milestoneFilter.append(option);
  });
}

function renderMilestoneRail() {
  elements.milestoneRail.replaceChildren();
  elements.milestoneRail.append(createAllMilestonesButton());

  state.milestones.forEach((milestone) => {
    const counts = countByStatus(milestone.tasks);
    const total = milestone.tasks.length;
    const percent = total === 0 ? 0 : Math.round((counts.done / total) * 100);
    const button = document.createElement("button");
    button.type = "button";
    button.className = "milestone-button";
    button.dataset.milestoneId = milestone.id;
    button.setAttribute("aria-pressed", String(state.filters.milestone === milestone.id));

    const id = document.createElement("span");
    id.className = "milestone-id";
    id.textContent = `${milestone.id} / ${milestone.stage}`;

    const name = document.createElement("span");
    name.className = "milestone-name";
    name.textContent = milestone.name;

    const progress = document.createElement("span");
    progress.className = "milestone-progress";

    const progressBar = document.createElement("span");
    progressBar.className = "milestone-progress-bar";
    const progressFill = document.createElement("span");
    progressFill.style.width = `${percent}%`;
    progressBar.append(progressFill);

    const progressText = document.createElement("span");
    progressText.textContent = `${counts.done}/${total}`;

    progress.append(progressBar, progressText);
    button.append(id, name, progress);
    button.addEventListener("click", () => selectMilestone(milestone.id));
    elements.milestoneRail.append(button);
  });
}

function createAllMilestonesButton() {
  const button = document.createElement("button");
  button.type = "button";
  button.className = "milestone-button";
  button.dataset.milestoneId = "all";
  button.setAttribute("aria-pressed", String(state.filters.milestone === "all"));

  const id = document.createElement("span");
  id.className = "milestone-id";
  id.textContent = "ALL / PORTFOLIO";

  const name = document.createElement("span");
  name.className = "milestone-name";
  name.textContent = "全部里程碑";

  const progress = document.createElement("span");
  progress.className = "milestone-progress";
  const counts = countByStatus(state.tasks);
  progress.textContent = `${counts.done}/${state.tasks.length} 已完成`;

  button.append(id, name, progress);
  button.addEventListener("click", () => selectMilestone("all"));
  return button;
}

function selectMilestone(milestoneId) {
  state.filters.milestone = milestoneId;
  elements.milestoneFilter.value = milestoneId;
  renderMilestoneRail();
  renderTasks();
}

function renderNextTask() {
  const nextTask =
    state.tasks.find((task) => task.status === "in_progress") ||
    state.tasks.find((task) => task.status === "blocked") ||
    state.tasks.find((task) => task.status === "todo");

  if (!nextTask) {
    elements.nextTaskTitle.textContent = "全部任务已完成";
    elements.nextTaskMeta.textContent = `${state.tasks.length} / ${state.tasks.length} 项`;
    return;
  }

  elements.nextTaskTitle.textContent = nextTask.title;
  elements.nextTaskMeta.textContent = `${nextTask.id} · ${nextTask.milestoneId} ${nextTask.milestoneName} · ${nextTask.priority}`;
}

function renderTasks() {
  const visibleTasks = getVisibleTasks();
  elements.taskBody.replaceChildren();

  visibleTasks.forEach((task) => {
    elements.taskBody.append(createTaskRow(task));
  });

  elements.emptyState.hidden = visibleTasks.length !== 0;
  elements.visibleCount.textContent = `显示 ${visibleTasks.length} / ${state.tasks.length} 项任务`;
}

function getVisibleTasks() {
  return state.tasks.filter((task) => {
    if (state.filters.status !== "all" && task.status !== state.filters.status) {
      return false;
    }

    if (state.filters.milestone !== "all" && task.milestoneId !== state.filters.milestone) {
      return false;
    }

    if (state.filters.priority !== "all" && task.priority !== state.filters.priority) {
      return false;
    }

    if (state.filters.search) {
      const haystack = `${task.id} ${task.title} ${task.milestoneName}`.toLocaleLowerCase("zh-CN");
      return haystack.includes(state.filters.search);
    }

    return true;
  });
}

function createTaskRow(task) {
  const row = document.createElement("tr");

  const identityCell = document.createElement("td");
  const identity = document.createElement("div");
  identity.className = "task-identity";
  const code = document.createElement("span");
  code.className = "task-code";
  code.textContent = task.id;
  const titleWrap = document.createElement("span");
  const title = document.createElement("span");
  title.className = "task-title";
  title.textContent = task.title;
  titleWrap.append(title);

  if (task.note) {
    const note = document.createElement("span");
    note.className = "task-note";
    note.textContent = task.note;
    titleWrap.append(note);
  }

  identity.append(code, titleWrap);
  identityCell.append(identity);

  const milestoneCell = document.createElement("td");
  const milestone = document.createElement("span");
  milestone.className = "milestone-chip";
  milestone.textContent = `${task.milestoneId} ${task.milestoneName}`;
  milestoneCell.append(milestone);

  const statusCell = document.createElement("td");
  const status = document.createElement("span");
  status.className = "status-badge";
  status.dataset.status = task.status;
  status.textContent = STATUS_META[task.status].label;
  statusCell.append(status);

  const priorityCell = document.createElement("td");
  const priority = document.createElement("span");
  priority.className = "priority-label";
  priority.dataset.priority = task.priority || "";
  priority.textContent = task.priority || "--";
  priorityCell.append(priority);

  const typeCell = document.createElement("td");
  const type = document.createElement("span");
  type.className = "type-label";
  type.textContent = task.type || "--";
  typeCell.append(type);

  const dateCell = document.createElement("td");
  const date = document.createElement("span");
  date.className = "date-label";
  date.textContent = formatDate(task.updatedAt);
  dateCell.append(date);

  row.append(identityCell, milestoneCell, statusCell, priorityCell, typeCell, dateCell);
  return row;
}

function countByStatus(tasks) {
  return tasks.reduce(
    (counts, task) => {
      counts[task.status] += 1;
      return counts;
    },
    { todo: 0, in_progress: 0, blocked: 0, done: 0 }
  );
}

function formatDate(value) {
  if (!value) {
    return "--";
  }

  const date = new Date(`${value}T00:00:00`);

  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return new Intl.DateTimeFormat("zh-CN", {
    year: "numeric",
    month: "2-digit",
    day: "2-digit"
  }).format(date);
}

function showLoadError(error) {
  elements.loadError.hidden = false;
  elements.loadErrorMessage.textContent =
    `${error.message}。请确认 data/progress.json 存在，并通过 HTTP 服务器打开页面。`;
}
