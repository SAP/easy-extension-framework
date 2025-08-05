const hac = {};
if (!hac) {
}
hac.global = {};

// global settings
hac.global.timeToFade = 1000; // ms

hac.global.err = (errorThrown) => {
  console.error(errorThrown);
};

/**
 * Displays global notice message
 */
hac.global.notify = (msg) => {
  console.log(msg);
};

/**
 * Displays global error message
 */
hac.global.error = (msg) => {
  console.error(msg);
};
