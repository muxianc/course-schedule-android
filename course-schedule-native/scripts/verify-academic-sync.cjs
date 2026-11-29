// Run with: node scripts/verify-academic-sync.cjs <path-to-jsdom-module>
// Exercises the actual WebView sync script against HTML and mocked school responses.
const fs = require('node:fs');
const path = require('node:path');
const assert = require('node:assert/strict');
const { JSDOM } = require(process.argv[2] || 'jsdom');

const source = fs.readFileSync(path.join(__dirname, '../app/src/main/java/com/example/courseschedule/ui/academic/AcademicWebLoginScreen.kt'), 'utf8');
const script = source.split('internal fun academicInfoScript(')[1].split('"""')[1]
  .replace('${JSONObject.quote(currentAcademicTerm(today))}', '"2026-2027-1"')
  .replace('${today.monthValue == 7}', 'false')
  .replace('${ACADEMIC_GRADE_SCAN_ROW_LIMIT}', '240')
  .replace('$reportResult', 'window.AcademicProbe.onInfoResult(JSON.stringify(results));');
assert.ok(!script.includes('${'), 'Unresolved Kotlin interpolation in sync script');

function schedule(term, { empty = false, unknownField = false, blankSelection = false, fieldName = 'xnxq01', terms = ['2026-2027-2', '2026-2027-1'] } = {}) {
  const field = unknownField ? 'unrecognizedTerm' : fieldName;
  const options = (blankSelection ? [''].concat(terms) : terms).map(value =>
    `<option value="${value}" ${value === term ? 'selected' : ''}>${value || '请选择'}</option>`).join('');
  return `<html><head><title>学生课表</title></head><body>
    <form><select name="${field}">${options}</select><input name="zc" value=""></form>
    <table><tr><th>节次</th><th>星期一</th><th>星期二</th></tr>
      <tr><td>第1-2节</td><td>${empty ? '' : '高等数学<br>1-16周<br>教学楼101'}</td><td></td></tr>
    </table></body></html>`;
}

async function run(initial, respond, otherPages = {}) {
  const dom = new JSDOM('<html></html>', { url: 'https://jw.cdut.edu.cn/jsxsd/', runScripts: 'outside-only' });
  const calls = [];
  try {
    const result = new Promise((resolve, reject) => {
      dom.window.AcademicProbe = { onInfoResult: json => resolve(JSON.parse(json)) };
      dom.window.setTimeout(() => reject(new Error('Sync script did not complete')), 3000);
    });
    dom.window.fetch = async (url, init) => {
      calls.push({ url, ...init });
      if (url.includes('xskb_list')) {
        const reply = init.method === 'POST' ? respond(new URLSearchParams(init.body)) : initial;
        if (reply instanceof Error) throw reply;
        return { status: reply.status || 200, text: async () => reply.html || reply };
      }
      return { status: 200, text: async () => otherPages[url] || '<html><title>查询结果</title><body></body></html>' };
    };
    dom.window.eval(script);
    const pages = await result;
    return { pages, page: pages.find(page => page.name === '课表'), calls: calls.filter(call => call.url.includes('xskb_list')) };
  } finally {
    dom.window.close();
  }
}

(async () => {
  let result = await run(schedule('2026-2027-2'), body => {
    assert.equal(body.get('xnxq01'), '2026-2027-1');
    return schedule('2026-2027-1');
  });
  assert.equal(result.page.term, '2026-2027-1');
  assert.equal(result.page.courses.length, 1);
  assert.equal(result.calls.length, 2);
  console.log('PASS next semester default is replaced by an explicit current-term query');

  result = await run(schedule('2026-2027-1'), () => { throw new Error('Unexpected POST'); });
  assert.equal(result.page.term, '2026-2027-1');
  assert.equal(result.page.courses.length, 1);
  assert.equal(result.calls.length, 1);
  console.log('PASS current semester response needs no extra request');

  result = await run(schedule('2026-2027-1', { fieldName: 'xnxq01id' }), () => { throw new Error('Unexpected POST'); });
  assert.equal(result.page.term, '2026-2027-1');
  assert.equal(result.page.courses.length, 1);
  assert.equal(result.calls.length, 1);
  console.log('PASS actual school xnxq01id selection overrides the first future option');

  result = await run(schedule('2026-2027-2', { fieldName: 'xnxq01id' }), body => {
    assert.equal(body.get('xnxq01id'), '2026-2027-1');
    assert.equal(body.has('xnxq01'), false);
    return schedule('2026-2027-1', { fieldName: 'xnxq01id' });
  });
  assert.equal(result.page.term, '2026-2027-1');
  assert.equal(result.page.courses.length, 1);
  console.log('PASS actual school semester field is used for the explicit query');

  result = await run(schedule('2026-2027-2'), () => schedule('2026-2027-2'));
  assert.match(result.page.scheduleError, /未返回所查询学期/);
  console.log('PASS server ignoring the requested semester is rejected');

  result = await run(schedule('2026-2027-2', { unknownField: true }), () => schedule('2026-2027-2', { unknownField: true }));
  assert.equal(result.page.term, '');
  assert.match(result.page.scheduleError, /未返回所查询学期/);
  console.log('PASS dropdown option text cannot masquerade as a semester label');

  result = await run(schedule('', { blankSelection: true }), () => schedule('2026-2027-1'));
  assert.equal(result.page.term, '2026-2027-1');
  assert.equal(result.page.courses.length, 1);
  console.log('PASS blank dropdown selection triggers explicit current semester query');

  result = await run(schedule('2026-2027-1', { empty: true }), () => { throw new Error('Unexpected POST'); });
  assert.equal(result.page.term, '2026-2027-1');
  assert.equal(result.page.courses.length, 0);
  console.log('PASS empty course grid is preserved as empty for the import guard');

  const terms = ['2026-2027-2', '2026-2027-1', '2025-2026-2'];
  result = await run(schedule('2026-2027-2', { terms }), body => {
    const term = body.get('xnxq01');
    return schedule(term, { terms, empty: term === '2026-2027-1' });
  });
  assert.equal(result.page.term, '2025-2026-2');
  assert.equal(result.page.courses.length, 1);
  assert.equal(result.calls.length, 3);
  console.log('PASS empty latest semester falls back to a real recent schedule with its own term');

  result = await run(schedule('2026-2027-2'), () => ({ status: 503, html: '<html>Unavailable</html>' }));
  assert.equal(result.page.status, 503);
  console.log('PASS query failure cannot report a successful course sync');

  const validSchedule = schedule('2026-2027-1');
  result = await run(validSchedule);
  assert.equal(result.pages.find(page => page.name === '考试安排').dataVerified, false);
  assert.equal(result.pages.find(page => page.name === '成绩').dataVerified, false);
  console.log('PASS unrecognized HTTP 200 pages do not overwrite saved exams or grades');

  result = await run(validSchedule, undefined, {
    '/jsxsd/xsks/xsksap_query': '<html><body>当前未查询到考试安排记录</body></html>',
    '/jsxsd/kscj/cjcx_list': '<table><tr><th>开课学期</th><th>课程名称</th><th>成绩</th></tr><tr><td>2026-2027-1</td><td>高等数学</td><td>90</td></tr></table>'
  });
  assert.equal(result.pages.find(page => page.name === '考试安排').dataVerified, true);
  assert.equal(result.pages.find(page => page.name === '成绩').term, '2026-2027-1');
  console.log('PASS recognized empty exams and a published grade both sync');
})().catch(error => { console.error(error); process.exitCode = 1; });
