import jQuery from 'jquery';

jQuery(() => {
  const dataUrl = jQuery('#Extn-List').attr('config-data-url');
  const dataTable = jQuery('#Extn-List').dataTable({
    processing: true,
    paging: false,
    ajax: {
      url: dataUrl,
      dataSrc: '',
      data() {},
    },
    columns: [{ data: 'name' }, { data: 'version' }, { data: 'init' }],
  });
  window.dt = dataTable;
});
