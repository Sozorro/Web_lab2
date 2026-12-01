'use strict';

const form = document.getElementById("coord-inp");
const canvas = document.getElementById('graph');
const ctx = canvas.getContext('2d');

const SIZE_AREA = 400;
const R_PX = 150;

const startX = 20;
const endX = SIZE_AREA - startX;
const endY = 20;
const startY = SIZE_AREA - endY;
const centerY = (startY + endY) / 2;
const centerX = (startX + endX) / 2;

const FONT_SIZE = 14;
const GRAPH_STYLE = {
    font: `bold ${FONT_SIZE}px sans-serif`,
    fontSize: FONT_SIZE,
    color: 'black',
    lineWidth: 2
};

function drawFigure(cx, cy, r) {
    ctx.save();
    ctx.fillStyle = 'rgba(51, 153, 255, 0.8)';

    ctx.beginPath();
    ctx.moveTo(cx, cy);
    ctx.lineTo(cx + r/2, cy);
    ctx.lineTo(cx, cy - r/2);
    ctx.closePath();
    ctx.fill();

    ctx.beginPath();
    ctx.moveTo(cx, cy);
    ctx.lineTo(cx, cy - r/2);
    ctx.lineTo(cx - r, cy - r/2);
    ctx.lineTo(cx - r, cy);
    ctx.closePath();
    ctx.fill();

    ctx.beginPath();
    ctx.moveTo(cx, cy);
    ctx.arc(cx, cy, r, Math.PI/2, Math.PI);
    ctx.closePath();
    ctx.fill();
    ctx.restore();
}

function drawAxes(sx, cx, ex, sy, cy, ey) {
    ctx.save();
    ctx.fillStyle = GRAPH_STYLE.color;
    ctx.strokeStyle = GRAPH_STYLE.color;
    ctx.font = GRAPH_STYLE.font;
    ctx.lineWidth = GRAPH_STYLE.lineWidth;
    const shiftForText = GRAPH_STYLE.fontSize / 2;

    ctx.beginPath();
    ctx.moveTo(sx, cy);
    ctx.lineTo(ex, cy);
    ctx.stroke();

    ctx.beginPath();
    ctx.moveTo(cx, sy);
    ctx.lineTo(cx, ey);
    ctx.stroke();

    ctx.beginPath();
    ctx.moveTo(ex, cy + shiftForText);
    ctx.lineTo(ex, cy - shiftForText);
    ctx.lineTo(ex + shiftForText, cy);
    ctx.closePath();
    ctx.fill();

    ctx.fillText('X', ex + shiftForText, cy + shiftForText);

    ctx.beginPath();
    ctx.moveTo(cx + shiftForText, ey);
    ctx.lineTo(cx - shiftForText, ey);
    ctx.lineTo(cx, ey - shiftForText);
    ctx.closePath();
    ctx.fill();

    ctx.fillText('Y', cx + shiftForText, ey - shiftForText);
    ctx.restore();
}

function drawXMark(text, x, y) {
    ctx.save();
    ctx.fillStyle = GRAPH_STYLE.color;
    ctx.strokeStyle = GRAPH_STYLE.color;
    ctx.font = GRAPH_STYLE.font;
    const shiftForText = GRAPH_STYLE.fontSize / 2;

    ctx.beginPath();
    ctx.moveTo(x, y - shiftForText);
    ctx.lineTo(x, y + shiftForText);
    ctx.stroke();

    ctx.textAlign = 'center';
    ctx.textBaseline = 'bottom';
    ctx.fillText(text, x, y - shiftForText);
    ctx.restore();
}

function drawYMark(text, x, y) {
    ctx.save();
    ctx.fillStyle = GRAPH_STYLE.color;
    ctx.strokeStyle = GRAPH_STYLE.color;
    ctx.font = GRAPH_STYLE.font;
    const shiftForText = GRAPH_STYLE.fontSize / 2;

    ctx.beginPath();
    ctx.moveTo(x - shiftForText, y);
    ctx.lineTo(x + shiftForText, y);
    ctx.stroke();

    ctx.textAlign = 'left';
    ctx.textBaseline = 'middle';
    ctx.fillText(text, x + shiftForText, y);
    ctx.restore();
}

function drawArea(){
    drawFigure(centerX, centerY, R_PX);
    drawAxes(startX, centerX, endX, startY, centerY, endY);

    drawXMark('R', centerX + R_PX, centerY);
    drawXMark('R/2', centerX + R_PX / 2, centerY);
    drawXMark('-R/2', centerX - R_PX / 2, centerY);
    drawXMark('-R', centerX - R_PX, centerY);

    drawYMark('-R', centerX, centerY + R_PX);
    drawYMark('-R/2', centerX, centerY + R_PX / 2);
    drawYMark('R/2', centerX, centerY - R_PX / 2);
    drawYMark('R', centerX, centerY - R_PX);
}

function redraw(){
    ctx.clearRect(0, 0, SIZE_AREA, SIZE_AREA);
    drawArea();
}

redraw();

const boxX = form.querySelectorAll('input[name="x"]');

function checkX(){
    const validX = [...boxX].some(box => box.checked);
    boxX[0].setCustomValidity(validX ? "" : "Выберите хотя бы одно значение X");
}

boxX.forEach(box => box.addEventListener("change", checkX));
form.addEventListener("reset", () => setTimeout(checkX));
checkX();


form.elements.y.addEventListener('input', () => 
    {form.elements.y.setCustomValidity('')});

let selectedR = null;
const warnR = document.createElement('input');
warnR.type = 'text';
warnR.tabIndex = -1;
warnR.style.cssText = 'position: absolute; opacity: 0; width: 1px; height: 1px; pointer-events: none;';
form.querySelector('input[name="r"]').after(warnR);

form.querySelectorAll('input[name="r"]')
    .forEach(btn => btn.addEventListener("click", () => {
        selectedR = btn.value;
        warnR.value = selectedR;
        warnR.setCustomValidity('');
        form.querySelectorAll('input[name="r"]').forEach(b => b.classList.toggle('selected', b === btn))
    }));

form.addEventListener("reset", () => {
    selectedR = null;
    warnR.value = '';
    warnR.setCustomValidity('');
    form.querySelectorAll('input[name="r"]')
        .forEach(b => b.classList.remove('selected'))
});

function parseY(text) {
    const str = text.trim().replace(',', '.');
    if(str === "") {
        return null;
    }
    const num = Number(str);
    if(!Number.isFinite(num) || -5 > num || num > 5) {
        return null;
    }
    return num;
}

/*function isHit(x, y, r){
    const EPS = 1e-9;
    if (x <= 0 && y >= 0) {
        return x * x + y * y <= (r / 2) * (r / 2) + EPS;
    }
    if (x <= 0 && y <= 0) {
        return x >= -r - EPS && y >= -r - EPS;
    }
    if (x >= 0 && y >= 0) {
        return y >= x - r - EPS;
    }
    return false;
}*/

// AJAX
function sendToServer(x, y, r) {
    return new Promise((resolve, reject) => {
        const xhr = new XMLHttpRequest();
        xhr.open('GET', `/api/check?x=${x}&y=${y}&r=${r}`, true);
        
        xhr.onreadystatechange = function() {
            if (xhr.readyState === 4) {
                if (xhr.status === 200) {
                    try {
                        const response = JSON.parse(xhr.responseText);
                        console.log('Ответ сервера:', response);
                        resolve(response);
                    } catch (e) {
                        console.error('Ошибка парсинга ответа:', e);
                        reject(e);
                    }
                } else {
                    let msg = 'HTTP ' + xhr.status;
                    try { 
                        msg = JSON.parse(xhr.responseText).error || msg; 
                    } catch {}
                    reject(new Error(msg));
                }
            }
        };
        
        xhr.onerror = function() {
            reject(new Error('Сетевая ошибка'));
        };
        
        xhr.send();
    });
}

const STORAGE_KEY = 'lab2-results';
const tableBody = document.getElementById('result-body');

function loadResults() {
    try {
        const data = JSON.parse(localStorage.getItem(STORAGE_KEY) ?? '[]');
        return Array.isArray(data) ? data : [];
    } catch {
        console.warn("Ошибка при загрузке данных из localStorage");
        return [];
    }
}

function saveResults() {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(results));
}

function renderTable() {
    tableBody.replaceChildren();
    for (const res of results) {
        const tr = document.createElement('tr');
        const cells = [
            res.x,
            res.y,
            res.r,
            res.hit ? 'Попала' : 'Мимо',
            res.currentTime,
            res.executionTime
        ];
        for (const value of cells) {
            const td = document.createElement('td');
            td.textContent = value;
            tr.append(td);
        }
        tableBody.append(tr);
    }
}
let results = loadResults();

document.getElementById('clear-btn').addEventListener('click', () => {
    results = [];
    saveResults();
    renderTable();
});

renderTable();



    
form.addEventListener('submit', async function(event) {
    event.preventDefault();


    const boxStrX = [...form.querySelectorAll('input[name="x"]:checked')].map(box => box.value);
    const boxNumX = boxStrX.map(box => Number(box));
    
    const strY = form.elements.y;
    const coordY = parseY(strY.value);
    if (coordY === null) {
        strY.setCustomValidity('Y должно быть корректным числом от -5 до 5');
        strY.reportValidity();
        return;
    }

    if (selectedR === null) {
        warnR.setCustomValidity('Выберите значение R');
        warnR.focus();
        warnR.reportValidity();
        return;
    }
    const coordR = Number(selectedR);

    /*for (const coordX of boxNumX) {
        results.unshift({ x: coordX, y: coordY, r: coordR, hit: isHit(coordX, coordY, coordR), time: Date.now() });
    }*/

    for (const coordX of boxNumX) {
        try {
            const response = await sendToServer(coordX, coordY, coordR);
            results.unshift({
                x: response.x, y: response.y, r: response.r, hit: response.hit,
                currentTime: response.currentTime, executionTime: response.executionTime
            });
        } catch (error) {
            console.error('Ошибка при отправке точки:', error);
            console.error('Ошибка связи с сервером: ' + error.message);
        }
    }

    saveResults();
    renderTable();
});