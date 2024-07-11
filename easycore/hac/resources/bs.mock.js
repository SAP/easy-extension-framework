const hac = {};
if (!hac) {
}

$(function() {
	hac.global = {};

	// global settings
	hac.global.timeToFade = 1000; // ms

	hac.global.err = function(errorThrown) {
		console.error(errorThrown);
	}

	/**
	 * Displays global notice message
	 */
	hac.global.notify = function(msg) {
		console.log(msg);
	};

	/**
	 * Displays global error message
	 */
	hac.global.error = function(msg) {
		console.error(msg);
	};

});
