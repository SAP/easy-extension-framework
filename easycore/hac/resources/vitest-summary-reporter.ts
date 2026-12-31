/**
 * Custom Vitest reporter that displays a summary table
 */
import type { Reporter, TestModule, TestRunEndReason } from 'vitest/node';

export default class SummaryReporter implements Reporter {
  onTestRunEnd(testModules: ReadonlyArray<TestModule>, _unhandledErrors: ReadonlyArray<unknown>, reason: TestRunEndReason) {
    if (!testModules || testModules.length === 0) {
      return;
    }

    // Group tests by file
    const testsByFile: Record<string, { passed: number; failed: number; skipped: number; total: number }> = {};

    for (const testModule of testModules) {
      const fileName = testModule.moduleId.replace(process.cwd(), '').replace(/^\//, '');
      let passed = 0;
      let failed = 0;
      let skipped = 0;
      let total = 0;

      for (const testCase of testModule.children.allTests()) {
        total++;
        const state = testCase.result()?.state;
        if (state === 'skipped' || state === 'pending') {
          skipped++;
        } else if (state === 'passed') {
          passed++;
        } else if (state === 'failed') {
          failed++;
        }
      }

      testsByFile[fileName] = { passed, failed, skipped, total };
    }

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
    } else if (reason !== 'passed') {
      // For example a file that can't be loaded: none of its tests is counted
      console.log(`\n  ❌ Test run ${reason}, see the errors above`);
    } else if (totalSkipped > 0) {
      console.log(`\n  ✅ All tests passed (${totalSkipped} skipped)`);
    } else {
      console.log(`\n  ✅ All ${totalTests} tests passed!`);
    }
    console.log('\n');
  }
}
