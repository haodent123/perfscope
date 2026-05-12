import { defHttp } from '/@/utils/http/axios';

export interface QuoteParams {
  customerName?: string;
  routeCode?: string;
  portFrom?: string;
  portTo?: string;
  bidResult?: number;
  transportType?: string;
  periodStart?: string;
  periodEnd?: string;
  pageNo?: number;
  pageSize?: number;
}

export const getQuoteList = (params: QuoteParams) => {
  return defHttp.get({ url: '/freight/quoteHistory/list', params });
};

export const addQuote = (data: any) => {
  return defHttp.post({ url: '/freight/quoteHistory/add', data });
};

export const editQuote = (data: any) => {
  return defHttp.put({ url: '/freight/quoteHistory/edit', data });
};

export const deleteQuote = (id: string) => {
  return defHttp.delete({ url: '/freight/quoteHistory/delete', params: { id } });
};

export const previewQuoteImport = (file: File) => {
  const formData = new FormData();
  formData.append('file', file);
  return defHttp.post({ url: '/freight/quoteHistory/importQuote/preview', data: formData });
};

export const confirmQuoteImport = (importId: string) => {
  return defHttp.post({ url: '/freight/quoteHistory/importQuote/confirm', params: { importId } });
};

export const exportQuote = (params: QuoteParams) => {
  return defHttp.get({ url: '/freight/quoteHistory/exportXls', params, responseType: 'blob' });
};
