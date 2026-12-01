(() => {
  const STORAGE_KEY = "warehouse_boxcalc_catalog_v1";
  const MAX_SEGMENT_DIGITS = 7;

  const DEFAULT_PRODUCTS = [
    {
      id: "preset-tonal",
      name: "Тонал",
      levels: [
        { id: "t-big", name: "Большая коробка", countPerUnit: 12 },
        { id: "t-mid", name: "Средняя коробка", countPerUnit: 6 },
      ],
    },
    {
      id: "preset-rumyana",
      name: "Румяна",
      levels: [
        { id: "r-big", name: "Большая коробка", countPerUnit: 12 },
        { id: "r-mid", name: "Средняя коробка", countPerUnit: 8 },
      ],
    },
    {
      id: "preset-tint",
      name: "Тинт",
      levels: [
        { id: "ti-big", name: "Большая коробка", countPerUnit: 32 },
        { id: "ti-mid", name: "Средняя коробка", countPerUnit: 6 },
      ],
    },
    {
      id: "preset-blesk",
      name: "Блеск",
      levels: [
        { id: "b-big", name: "Большая коробка", countPerUnit: 12 },
        { id: "b-mid", name: "Средняя коробка", countPerUnit: 24 },
      ],
    },
    {
      id: "preset-concealer",
      name: "Консилер",
      levels: [
        { id: "c-big", name: "Большая коробка", countPerUnit: 24 },
        { id: "c-mid", name: "Средняя коробка", countPerUnit: 12 },
      ],
    },
    {
      id: "preset-teni-new",
      name: "Тени новые",
      levels: [
        { id: "tn-big", name: "Большая коробка", countPerUnit: 12 },
        { id: "tn-mid", name: "Средняя коробка", countPerUnit: 48 },
      ],
    },
    {
      id: "preset-miniki",
      name: "Миники",
      levels: [
        { id: "m-big", name: "Большая коробка", countPerUnit: 12 },
        { id: "m-mid", name: "Средняя коробка", countPerUnit: 24 },
      ],
    },
  ];

  function uid() {
    if (typeof crypto !== "undefined" && crypto.randomUUID) {
      return crypto.randomUUID();
    }
    return "id-" + Date.now().toString(36) + "-" + Math.random().toString(36).slice(2, 8);
  }

  function cloneProducts(list) {
    return list.map((p) => ({
      id: String(p.id),
      name: String(p.name),
      levels: Array.isArray(p.levels)
        ? p.levels.map((l) => ({
            id: String(l.id || uid()),
            name: String(l.name),
            countPerUnit: Math.max(1, parseInt(l.countPerUnit, 10) || 1),
          }))
        : [],
    }));
  }

  function loadCatalog() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (parsed && Array.isArray(parsed.products)) {
          const products = cloneProducts(parsed.products);
          const selectedId =
            products.some((p) => p.id === parsed.selectedProductId)
              ? parsed.selectedProductId
              : products[0]?.id || null;
          return { products, selectedProductId: selectedId };
        }
      }
    } catch (_) {
      // Fallback to default catalog if storage is unavailable or corrupted
    }
    const defaults = cloneProducts(DEFAULT_PRODUCTS);
    const initial = { products: defaults, selectedProductId: defaults[0]?.id || null };
    saveCatalog(initial);
    return initial;
  }

  function saveCatalog(catalog) {
    try {
      localStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({
          products: catalog.products,
          selectedProductId: catalog.selectedProductId,
        })
      );
    } catch (_) {
      // Ignore quota / private mode errors gracefully
    }
  }

  function piecesPerLevel(levels) {
    if (!levels || levels.length === 0) return [];
    const result = new Array(levels.length);
    let multiplier = 1;
    for (let i = levels.length - 1; i >= 0; i--) {
      const count = Math.max(1, parseInt(levels[i].countPerUnit, 10) || 1);
      multiplier = multiplier * count;
      result[i] = multiplier;
    }
    return result;
  }

  function totalPiecesPerTopLevel(product) {
    const sizes = piecesPerLevel(product.levels);
    return sizes.length > 0 ? sizes[0] : 1;
  }

  function calculate(product, targetPieces) {
    const safeTarget = Math.max(0, targetPieces);
    const sizes = piecesPerLevel(product.levels);
    let remaining = safeTarget;
    const levels = product.levels.map((level, idx) => {
      const unitPieces = sizes[idx];
      const count = unitPieces > 0 ? Math.floor(remaining / unitPieces) : 0;
      const totalPieces = count * unitPieces;
      remaining -= totalPieces;
      return {
        levelId: level.id,
        name: level.name,
        count,
        piecesPerUnit: unitPieces,
        totalPieces,
      };
    });
    return { targetPieces: safeTarget, levels, loosePieces: remaining };
  }

  function evaluateExpression(expression) {
    if (!expression) return 0;
    return expression.split("+").reduce((sum, part) => {
      const trimmed = part.trim();
      if (!trimmed) return sum;
      const num = parseInt(trimmed, 10);
      return Number.isFinite(num) ? sum + num : sum;
    }, 0);
  }

  function formatNumber(num) {
    return String(Math.max(0, Math.floor(num))).replace(/\B(?=(\d{3})+(?!\d))/g, " ");
  }

  function formatPackagingSummary(product) {
    if (!product.levels.length) return "поштучно";
    const top = totalPiecesPerTopLevel(product);
    if (product.levels.length === 1) return `${formatNumber(top)} шт`;
    const chain = product.levels.map((l) => l.countPerUnit).join(" × ");
    return `${chain} = ${formatNumber(top)} шт`;
  }

  function formatFullLevelDescription(product) {
    if (!product.levels.length) return "Только штуки";
    const sizes = piecesPerLevel(product.levels);
    return product.levels
      .map((lvl, idx) => `${lvl.name}: ${formatNumber(sizes[idx])} шт`)
      .join(" • ");
  }

  // App state
  let catalog = loadCatalog();
  let expression = "";
  let listSearchQuery = "";
  let editingProductId = null;
  let editorLevels = [];

  // DOM refs
  const elCountLabel = document.getElementById("product-count-label");
  const elChipStripWrap = document.getElementById("chip-strip-wrap");
  const elChipTop = document.getElementById("chip-row-top");
  const elChipBottom = document.getElementById("chip-row-bottom");
  const elMainCalc = document.getElementById("main-calculator");
  const elEmptyState = document.getElementById("empty-state");
  const elActiveName = document.getElementById("active-product-name");
  const elActiveSummary = document.getElementById("active-product-summary");
  const elExprPreview = document.getElementById("expression-preview");
  const elQtyHint = document.getElementById("quantity-hint");
  const elQtyValue = document.getElementById("quantity-value");
  const elBreakdownList = document.getElementById("breakdown-list");
  const elKeyEquals = document.getElementById("key-equals");

  const elListBackdrop = document.getElementById("list-sheet-backdrop");
  const elListTitle = document.getElementById("list-sheet-title");
  const elSearchWrap = document.getElementById("search-box-wrap");
  const elSearchInput = document.getElementById("search-input");
  const elListItems = document.getElementById("product-list-items");
  const elImportInput = document.getElementById("file-import-input");

  const elEditorBackdrop = document.getElementById("editor-sheet-backdrop");
  const elEditorTitle = document.getElementById("editor-sheet-title");
  const elEditorDelete = document.getElementById("btn-editor-delete");
  const elEditorName = document.getElementById("editor-name");
  const elEditorLevels = document.getElementById("editor-levels");
  const elEditorSummary = document.getElementById("editor-summary");
  const elEditorSave = document.getElementById("btn-editor-save");

  function getSelectedProduct() {
    return (
      catalog.products.find((p) => p.id === catalog.selectedProductId) ||
      catalog.products[0] ||
      null
    );
  }

  function renderChip(product, selectedId) {
    const isSelected = product.id === selectedId;
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "product-chip" + (isSelected ? " selected" : "");

    if (isSelected) {
      const dot = document.createElement("span");
      dot.className = "chip-dot";
      btn.appendChild(dot);
    }

    const nameSpan = document.createElement("span");
    nameSpan.textContent = product.name;
    btn.appendChild(nameSpan);

    const subSpan = document.createElement("span");
    subSpan.className = "chip-sub";
    subSpan.textContent = product.levels.length
      ? `${formatNumber(totalPiecesPerTopLevel(product))} шт`
      : "шт";
    btn.appendChild(subSpan);

    btn.addEventListener("click", () => {
      catalog.selectedProductId = product.id;
      saveCatalog(catalog);
      render();
    });
    return btn;
  }

  function render() {
    const products = catalog.products;
    const selected = getSelectedProduct();
    elCountLabel.textContent = `Товары (${products.length})`;

    if (products.length === 0) {
      elChipStripWrap.classList.add("hidden");
      elMainCalc.classList.add("hidden");
      elEmptyState.classList.remove("hidden");
      return;
    }

    elChipStripWrap.classList.remove("hidden");
    elMainCalc.classList.remove("hidden");
    elEmptyState.classList.add("hidden");

    // 2-row chip strip
    const splitIndex = Math.ceil(products.length / 2);
    const topProducts = products.slice(0, splitIndex);
    const bottomProducts = products.slice(splitIndex);

    elChipTop.replaceChildren(...topProducts.map((p) => renderChip(p, selected.id)));
    if (bottomProducts.length > 0) {
      elChipBottom.classList.remove("hidden");
      elChipBottom.replaceChildren(...bottomProducts.map((p) => renderChip(p, selected.id)));
    } else {
      elChipBottom.classList.add("hidden");
      elChipBottom.replaceChildren();
    }

    elActiveName.textContent = selected.name;
    elActiveSummary.textContent = formatPackagingSummary(selected);

    const targetPieces = evaluateExpression(expression);
    if (expression.includes("+")) {
      elExprPreview.textContent = `${expression.replaceAll("+", " + ")} =`;
      elExprPreview.classList.remove("hidden");
      elKeyEquals.classList.add("equals-ready");
    } else {
      elExprPreview.classList.add("hidden");
      elKeyEquals.classList.remove("equals-ready");
    }

    elQtyHint.textContent = expression ? "Количество" : "Введите заявку";
    elQtyValue.textContent = formatNumber(targetPieces);
    elQtyValue.classList.toggle("muted", targetPieces <= 0);

    const result = calculate(selected, targetPieces);
    const cards = [];

    result.levels.forEach((lvl) => {
      cards.push(
        createBreakdownCard({
          count: lvl.count,
          title: lvl.name,
          subtitle: `по ${formatNumber(lvl.piecesPerUnit)} шт • итого ${formatNumber(lvl.totalPieces)} шт`,
          highlighted: lvl.count > 0,
        })
      );
    });

    cards.push(
      createBreakdownCard({
        count: result.loosePieces,
        title: result.levels.length === 0 ? "Штуки" : "Штуки россыпью",
        subtitle: result.levels.length === 0 ? "поштучный учёт" : "остаток поштучно",
        highlighted: result.loosePieces > 0,
      })
    );

    elBreakdownList.replaceChildren(...cards);
  }

  function createBreakdownCard({ count, title, subtitle, highlighted }) {
    const card = document.createElement("div");
    card.className = "breakdown-card" + (highlighted ? " highlighted" : "");

    const meta = document.createElement("div");
    meta.className = "breakdown-meta";

    const titleRow = document.createElement("div");
    titleRow.className = "breakdown-title-row";

    if (highlighted) {
      const dot = document.createElement("span");
      dot.className = "breakdown-dot";
      titleRow.appendChild(dot);
    }

    const titleEl = document.createElement("span");
    titleEl.className = "breakdown-title";
    titleEl.textContent = title;
    titleRow.appendChild(titleEl);

    const subEl = document.createElement("span");
    subEl.className = "breakdown-sub";
    subEl.textContent = subtitle;

    meta.appendChild(titleRow);
    meta.appendChild(subEl);

    const countEl = document.createElement("div");
    countEl.className = "breakdown-count";
    countEl.textContent = formatNumber(count);

    card.appendChild(meta);
    card.appendChild(countEl);
    return card;
  }

  // Keypad handlers
  function onDigit(digit) {
    const lastPlus = expression.lastIndexOf("+");
    const segment = lastPlus >= 0 ? expression.slice(lastPlus + 1) : expression;
    const prefix = lastPlus >= 0 ? expression.slice(0, lastPlus + 1) : "";

    let updated = segment;
    if (digit === "00") {
      if (!segment || segment === "0") {
        updated = "0";
      } else if (segment.length + 2 <= MAX_SEGMENT_DIGITS) {
        updated = segment + "00";
      }
    } else {
      if (segment === "0") {
        updated = digit;
      } else if (segment.length < MAX_SEGMENT_DIGITS) {
        updated = segment + digit;
      }
    }
    expression = prefix + updated;
    render();
  }

  function onPlus() {
    if (expression && !expression.endsWith("+")) {
      expression += "+";
      render();
    }
  }

  function onBackspace() {
    if (expression) {
      expression = expression.slice(0, -1);
      render();
    }
  }

  function onClear() {
    expression = "";
    render();
  }

  function onEquals() {
    if (!expression.includes("+")) return;
    const total = evaluateExpression(expression);
    expression = total > 0 ? String(total) : "";
    render();
  }

  document.querySelector(".keypad").addEventListener("click", (e) => {
    const btn = e.target.closest("button[data-action]");
    if (!btn) return;
    const action = btn.dataset.action;
    if (action === "digit") onDigit(btn.dataset.val);
    else if (action === "plus") onPlus();
    else if (action === "backspace") onBackspace();
    else if (action === "clear") onClear();
    else if (action === "equals") onEquals();
  });

  // Physical keyboard support (convenient on desktop)
  document.addEventListener("keydown", (e) => {
    if (!elListBackdrop.classList.contains("hidden") || !elEditorBackdrop.classList.contains("hidden")) {
      if (e.key === "Escape") {
        closeListSheet();
        closeEditorSheet();
      }
      return;
    }
    if (e.key >= "0" && e.key <= "9") onDigit(e.key);
    else if (e.key === "+") onPlus();
    else if (e.key === "Backspace") onBackspace();
    else if (e.key === "Escape" || e.key === "Delete") onClear();
    else if (e.key === "Enter" || e.key === "=") onEquals();
  });

  // Product list sheet
  function openListSheet() {
    listSearchQuery = "";
    elSearchInput.value = "";
    renderListSheet();
    elListBackdrop.classList.remove("hidden");
  }

  function closeListSheet() {
    elListBackdrop.classList.add("hidden");
  }

  function renderListSheet() {
    const products = catalog.products;
    elListTitle.textContent = `ТОВАРЫ (${products.length})`;
    elSearchWrap.classList.toggle("hidden", products.length <= 4);

    const q = listSearchQuery.trim().toLowerCase();
    const filtered = q
      ? products.filter((p) => p.name.toLowerCase().includes(q))
      : products;

    if (filtered.length === 0) {
      const empty = document.createElement("div");
      empty.style.textAlign = "center";
      empty.style.padding = "24px 0";
      empty.style.color = "var(--text-secondary)";
      empty.textContent = products.length === 0 ? "Список товаров пуст" : "Ничего не найдено";
      elListItems.replaceChildren(empty);
      return;
    }

    const selected = getSelectedProduct();
    const nodes = filtered.map((product) => {
      const item = document.createElement("div");
      item.className = "list-item" + (selected && product.id === selected.id ? " selected" : "");

      const dot = document.createElement("span");
      dot.className = "list-item-dot";
      item.appendChild(dot);

      const main = document.createElement("div");
      main.className = "list-item-main";
      main.addEventListener("click", () => {
        catalog.selectedProductId = product.id;
        saveCatalog(catalog);
        closeListSheet();
        render();
      });

      const nameEl = document.createElement("div");
      nameEl.className = "list-item-name";
      nameEl.textContent = product.name;

      const descEl = document.createElement("div");
      descEl.className = "list-item-desc";
      descEl.textContent = formatFullLevelDescription(product);

      main.appendChild(nameEl);
      main.appendChild(descEl);
      item.appendChild(main);

      const editBtn = document.createElement("button");
      editBtn.type = "button";
      editBtn.className = "icon-btn";
      editBtn.title = "Редактировать";
      editBtn.innerHTML =
        '<svg class="icon-md" viewBox="0 0 24 24"><path d="M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zm17.71-10.21a1 1 0 0 0 0-1.41l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z" fill="currentColor"/></svg>';
      editBtn.addEventListener("click", () => {
        closeListSheet();
        openEditorSheet(product);
      });
      item.appendChild(editBtn);

      const delBtn = document.createElement("button");
      delBtn.type = "button";
      delBtn.className = "icon-btn";
      delBtn.style.color = "var(--red)";
      delBtn.title = "Удалить";
      delBtn.innerHTML =
        '<svg class="icon-md" viewBox="0 0 24 24"><path d="M6 19a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z" fill="currentColor"/></svg>';
      delBtn.addEventListener("click", () => {
        if (confirm(`Удалить «${product.name}»?`)) {
          deleteProduct(product.id);
          renderListSheet();
        }
      });
      item.appendChild(delBtn);

      return item;
    });

    elListItems.replaceChildren(...nodes);
  }

  // Product editor sheet
  function openEditorSheet(product = null) {
    editingProductId = product ? product.id : null;
    elEditorTitle.textContent = product ? "НАСТРОЙКА ТОВАРА" : "НОВЫЙ ТОВАР";
    elEditorDelete.classList.toggle("hidden", !product);
    elEditorName.value = product ? product.name : "";

    if (product) {
      editorLevels = product.levels.map((l) => ({
        id: l.id,
        name: l.name,
        countText: String(l.countPerUnit),
      }));
    } else {
      editorLevels = [
        { id: uid(), name: "Большая коробка", countText: "12" },
        { id: uid(), name: "Средняя коробка", countText: "6" },
      ];
    }

    renderEditorLevels();
    elEditorBackdrop.classList.remove("hidden");
  }

  function closeEditorSheet() {
    elEditorBackdrop.classList.add("hidden");
  }

  function renderEditorLevels() {
    if (editorLevels.length === 0) {
      const box = document.createElement("div");
      box.className = "level-card";
      box.style.color = "var(--text-secondary)";
      box.style.fontSize = "14px";
      box.textContent = "Нет коробок — расчёт будет только в штуках.";
      elEditorLevels.replaceChildren(box);
    } else {
      const parsedCounts = piecesPerLevel(
        editorLevels.map((l) => ({
          id: l.id,
          name: l.name.trim(),
          countPerUnit: Math.max(1, parseInt(l.countText, 10) || 1),
        }))
      );

      const cards = editorLevels.map((draft, index) => {
        const card = document.createElement("div");
        card.className = "level-card";

        const top = document.createElement("div");
        top.className = "level-card-top";

        const label = document.createElement("span");
        label.className = "sheet-kicker";
        label.textContent =
          index === 0 && editorLevels.length > 1
            ? `УРОВЕНЬ ${index + 1} (САМАЯ КРУПНАЯ)`
            : `УРОВЕНЬ ${index + 1}`;

        const topRight = document.createElement("div");
        topRight.style.display = "flex";
        topRight.style.alignItems = "center";
        topRight.style.gap = "8px";

        const belowValid = editorLevels
          .slice(index)
          .every((d) => (parseInt(d.countText, 10) || 0) >= 1);
        if (belowValid) {
          const eq = document.createElement("span");
          eq.className = "level-eq";
          eq.textContent = `= ${formatNumber(parsedCounts[index])} шт`;
          topRight.appendChild(eq);
        }

        const rmBtn = document.createElement("button");
        rmBtn.type = "button";
        rmBtn.className = "icon-btn";
        rmBtn.style.width = "26px";
        rmBtn.style.height = "26px";
        rmBtn.textContent = "✕";
        rmBtn.addEventListener("click", () => {
          editorLevels.splice(index, 1);
          renderEditorLevels();
        });
        topRight.appendChild(rmBtn);

        top.appendChild(label);
        top.appendChild(topRight);
        card.appendChild(top);

        const fields = document.createElement("div");
        fields.className = "level-fields";

        const nameWrap = document.createElement("div");
        nameWrap.className = "level-field-wrap";
        const nameLbl = document.createElement("span");
        nameLbl.className = "level-sub-label";
        nameLbl.textContent = "Название";
        const nameInput = document.createElement("input");
        nameInput.className = "text-input";
        nameInput.type = "text";
        nameInput.value = draft.name;
        nameInput.addEventListener("input", (e) => {
          draft.name = e.target.value;
          updateEditorSummaryAndValidation();
        });
        nameWrap.appendChild(nameLbl);
        nameWrap.appendChild(nameInput);

        const countWrap = document.createElement("div");
        countWrap.className = "level-field-wrap";
        const subUnit =
          index === editorLevels.length - 1
            ? "шт"
            : editorLevels[index + 1].name.trim() || "уровень ниже";
        const countLbl = document.createElement("span");
        countLbl.className = "level-sub-label";
        countLbl.textContent = `Внутри (${subUnit})`;
        const countInput = document.createElement("input");
        countInput.className = "text-input";
        countInput.type = "number";
        countInput.inputMode = "numeric";
        countInput.min = "1";
        countInput.value = draft.countText;
        countInput.addEventListener("input", (e) => {
          draft.countText = e.target.value.replace(/\D/g, "").slice(0, 5);
          e.target.value = draft.countText;
          updateEditorSummaryAndValidation();
          updateLevelEquivalents();
        });
        countWrap.appendChild(countLbl);
        countWrap.appendChild(countInput);

        fields.appendChild(nameWrap);
        fields.appendChild(countWrap);
        card.appendChild(fields);
        return card;
      });

      elEditorLevels.replaceChildren(...cards);
    }

    updateEditorSummaryAndValidation();
  }

  function updateLevelEquivalents() {
    const parsedCounts = piecesPerLevel(
      editorLevels.map((l) => ({
        id: l.id,
        name: l.name.trim(),
        countPerUnit: Math.max(1, parseInt(l.countText, 10) || 1),
      }))
    );
    const cards = elEditorLevels.querySelectorAll(".level-card");
    cards.forEach((card, index) => {
      const topRight = card.querySelector(".level-card-top > div");
      if (!topRight) return;
      const existingEq = topRight.querySelector(".level-eq");
      const belowValid = editorLevels
        .slice(index)
        .every((d) => (parseInt(d.countText, 10) || 0) >= 1);
      if (belowValid) {
        const text = `= ${formatNumber(parsedCounts[index])} шт`;
        if (existingEq) {
          existingEq.textContent = text;
        } else {
          const eq = document.createElement("span");
          eq.className = "level-eq";
          eq.textContent = text;
          topRight.prepend(eq);
        }
      } else if (existingEq) {
        existingEq.remove();
      }
    });
  }

  function updateEditorSummaryAndValidation() {
    const nameValid = elEditorName.value.trim().length > 0;
    const levelsValid = editorLevels.every(
      (d) => d.name.trim().length > 0 && (parseInt(d.countText, 10) || 0) >= 1
    );
    elEditorSave.disabled = !(nameValid && levelsValid);

    if (editorLevels.length === 0) {
      elEditorSummary.classList.add("hidden");
      return;
    }

    elEditorSummary.classList.remove("hidden");
    const countsValid = editorLevels.every((d) => (parseInt(d.countText, 10) || 0) >= 1);
    if (!countsValid) {
      elEditorSummary.classList.add("invalid");
      elEditorSummary.textContent = "Укажите количество (от 1) для каждого уровня";
      return;
    }

    elEditorSummary.classList.remove("invalid");
    const sizes = piecesPerLevel(
      editorLevels.map((l) => ({
        id: l.id,
        name: l.name.trim(),
        countPerUnit: parseInt(l.countText, 10),
      }))
    );
    const topName = editorLevels[0].name.trim() || "Тара";
    const total = sizes[0] || 1;
    if (editorLevels.length === 1) {
      elEditorSummary.textContent = `1 ${topName} = ${formatNumber(total)} шт`;
    } else {
      const chain = editorLevels
        .map((d, idx) => {
          const unit =
            idx === editorLevels.length - 1
              ? "шт"
              : editorLevels[idx + 1].name.trim() || "ед.";
          return `${d.countText} ${unit}`;
        })
        .join(" × ");
      elEditorSummary.textContent = `1 ${topName} = ${chain} (${formatNumber(total)} шт)`;
    }
  }

  function saveEditorProduct() {
    const name = elEditorName.value.trim();
    if (!name) return;

    const validLevels = [];
    for (const draft of editorLevels) {
      const lName = draft.name.trim();
      const count = parseInt(draft.countText, 10);
      if (!lName || !Number.isFinite(count) || count < 1) return;
      validLevels.push({ id: draft.id, name: lName, countPerUnit: count });
    }

    const product = {
      id: editingProductId || uid(),
      name,
      levels: validLevels,
    };

    const idx = catalog.products.findIndex((p) => p.id === product.id);
    if (idx >= 0) {
      catalog.products[idx] = product;
    } else {
      catalog.products.push(product);
    }
    catalog.selectedProductId = product.id;
    saveCatalog(catalog);
    closeEditorSheet();
    render();
  }

  function deleteProduct(productId) {
    catalog.products = catalog.products.filter((p) => p.id !== productId);
    if (catalog.selectedProductId === productId) {
      catalog.selectedProductId = catalog.products[0]?.id || null;
    }
    saveCatalog(catalog);
    render();
  }

  // Event wiring
  document.getElementById("btn-open-list").addEventListener("click", openListSheet);
  document.getElementById("btn-active-product").addEventListener("click", openListSheet);
  document.getElementById("btn-close-list").addEventListener("click", closeListSheet);
  document.getElementById("btn-add-product").addEventListener("click", () => openEditorSheet(null));
  document.getElementById("btn-empty-add").addEventListener("click", () => openEditorSheet(null));
  document.getElementById("btn-sheet-add").addEventListener("click", () => {
    closeListSheet();
    openEditorSheet(null);
  });
  document.getElementById("btn-edit-active").addEventListener("click", () => {
    const selected = getSelectedProduct();
    if (selected) openEditorSheet(selected);
  });

  elSearchInput.addEventListener("input", (e) => {
    listSearchQuery = e.target.value;
    renderListSheet();
  });

  elListBackdrop.addEventListener("click", (e) => {
    if (e.target === elListBackdrop) closeListSheet();
  });

  elEditorBackdrop.addEventListener("click", (e) => {
    if (e.target === elEditorBackdrop) closeEditorSheet();
  });

  elEditorName.addEventListener("input", updateEditorSummaryAndValidation);
  document.getElementById("btn-editor-cancel").addEventListener("click", closeEditorSheet);
  elEditorSave.addEventListener("click", saveEditorProduct);
  elEditorDelete.addEventListener("click", () => {
    if (!editingProductId) return;
    const p = catalog.products.find((x) => x.id === editingProductId);
    if (p && confirm(`Удалить «${p.name}»?`)) {
      deleteProduct(p.id);
      closeEditorSheet();
    }
  });

  document.getElementById("btn-add-level").addEventListener("click", () => {
    const defaultName =
      editorLevels.length === 0
        ? "Средняя коробка"
        : editorLevels.length === 1
        ? "Большая коробка"
        : editorLevels.length === 2
        ? "Паллета"
        : `Тара ${editorLevels.length + 1}`;
    const defaultCount =
      editorLevels.length === 0 ? "6" : editorLevels.length === 1 ? "12" : "10";
    editorLevels.unshift({ id: uid(), name: defaultName, countText: defaultCount });
    renderEditorLevels();
  });

  // Backup / Reset inside "Товары" sheet
  document.getElementById("btn-export-json").addEventListener("click", () => {
    const blob = new Blob([JSON.stringify(catalog, null, 2)], { type: "application/json" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = "sklad-tovary.json";
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
  });

  document.getElementById("btn-import-json").addEventListener("click", () => {
    elImportInput.value = "";
    elImportInput.click();
  });

  elImportInput.addEventListener("change", (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const parsed = JSON.parse(String(reader.result || ""));
        if (!parsed || !Array.isArray(parsed.products)) throw new Error("bad format");
        const imported = cloneProducts(parsed.products);
        catalog = {
          products: imported,
          selectedProductId:
            imported.some((p) => p.id === parsed.selectedProductId)
              ? parsed.selectedProductId
              : imported[0]?.id || null,
        };
        saveCatalog(catalog);
        renderListSheet();
        render();
      } catch (_) {
        alert("Не удалось прочитать файл копии.");
      }
    };
    reader.readAsText(file);
  });

  document.getElementById("btn-reset-defaults").addEventListener("click", () => {
    if (confirm("Восстановить 7 стандартных товаров? Добавленные вручную товары будут заменены.")) {
      const defaults = cloneProducts(DEFAULT_PRODUCTS);
      catalog = { products: defaults, selectedProductId: defaults[0]?.id || null };
      saveCatalog(catalog);
      renderListSheet();
      render();
    }
  });

  if ("serviceWorker" in navigator) {
    window.addEventListener("load", () => {
      navigator.serviceWorker.register("./sw.js").catch(() => {});
    });
  }

  render();
})();

