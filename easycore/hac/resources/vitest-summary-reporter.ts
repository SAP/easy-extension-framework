/**
 * Custom Vitest reporter that displays a summary table
 */
import type { Reporter, File } from 'vitest';

export default class SummaryReporter implements Reporter {
  onFinished(files?: File[]) {
    if (!files || files.length === 0) {
      return;
    }

    // Group tests by file
    const testsByFile: Record<string, { passed: number; failed: number; skipped: number; total: number }> = {};

    files.forEach((file) => {
      const fileName = file.name.replace(process.cwd(), '').replace(/^\//, '');
      let passed = 0;
      let failed = 0;
      let skipped = 0;
      let total = 0;

      const collectTests = (tasks: any[]) => {
        tasks.forEach((task) => {
          if (task.type === 'test') {
            total++;
            if (task.mode === 'skip' || task.mode === 'todo') {
              skipped++;
            } else if (task.result?.state === 'pass') {
              passed++;
            } else if (task.result?.state === 'fail') {
              failed++;
            }
          }
          if (task.tasks) {
            collectTests(task.tasks);
          }
        });
      };

      if (file.tasks) {
        collectTests(file.tasks);
      }

      testsByFile[fileName] = { passed, failed, skipped, total };
    });

    // Calculate totals
    let totalPassed = 0;
    let totalFailed = 0;
    let totalSkipped = 0;
    let totalTests = 0;

    Object.values(testsByFile).forEach((stats) => {
      totalPassed += stats.passed;
      totalFailed += stats.failed;
      totalSkipped += stats.skipped;
      totalTests += stats.total;
    });

    // Print summary table
    console.log('\n');
    console.log('═══════════════════════════════════════════════════════════════════════════════');
    console.log('                               TEST SUMMARY                                    ');
    console.log('═══════════════════════════════════════════════════════════════════════════════');
    console.log(
      '  File                                                 Passed  Failed  Skipped  Total'
    );
    console.log('───────────────────────────────────────────────────────────────────────────────');

    // Sort files alphabetically
    const sortedFiles = Object.entries(testsByFile).sort(([a], [b]) => a.localeCompare(b));

    sortedFiles.forEach(([file, stats]) => {
      const shortFile = file.length > 52 ? '...' + file.slice(-49) : file;
      const passedStr = stats.passed > 0 ? `\x1b[32m${String(stats.passed).padStart(4)}\x1b[0m` : '   -';
      const failedStr = stats.failed > 0 ? `\x1b[31m${String(stats.failed).padStart(4)}\x1b[0m` : '   -';
      const skippedStr = stats.skipped > 0 ? `\x1b[33m${String(stats.skipped).padStart(4)}\x1b[0m` : '   -';
      const totalStr = String(stats.total).padStart(4);

      console.log(
        `  ${shortFile.padEnd(52)} ${passedStr}   ${failedStr}   ${skippedStr}   ${totalStr}`
      );
    });

    console.log('───────────────────────────────────────────────────────────────────────────────');

    // Print totals
    const passedStr = totalPassed > 0 ? `\x1b[32m${String(totalPassed).padStart(4)}\x1b[0m` : '   -';
    const failedStr = totalFailed > 0 ? `\x1b[31m${String(totalFailed).padStart(4)}\x1b[0m` : '   -';
    const skippedStr = totalSkipped > 0 ? `\x1b[33m${String(totalSkipped).padStart(4)}\x1b[0m` : '   -';
    const totalStr = String(totalTests).padStart(4);

    console.log(
      `  ${'TOTAL'.padEnd(52)} ${passedStr}   ${failedStr}   ${skippedStr}   ${totalStr}`
    );

    console.log('═══════════════════════════════════════════════════════════════════════════════');

    // Print status
    if (totalFailed > 0) {
      console.log(`\n  ❌ Tests failed: ${totalFailed}/${totalTests}`);
    } else if (totalSkipped > 0) {
      console.log(`\n  ✅ All tests passed (${totalSkipped} skipped)`);
    } else {
      console.log(`\n  ✅ All ${totalTests} tests passed!`);
    }
    console.log('\n');
  }
}
