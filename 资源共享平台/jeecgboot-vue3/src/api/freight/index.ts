import { defHttp } from '/@/utils/http/axios';

export interface IndexParams {
  indexName?: string;
  routeCode?: string;
  transportType?: string;
  periodStart?: string;
  periodEnd?: string;
  pageNo?: number;
  pageSize?: number;
}

export const getIndexList = (params: IndexParams) => {
  return defHttp.get({ url: '/freight/index/list', params });
};

export const addIndex = (data: any) => {
  return defHttp.post({ url: '/freight/index/add', data });
};

export const editIndex = (data: any) => {
  return defHttp.put({ url: '/freight/index/edit', data });
};

export const deleteIndex = (id: string) => {
  return defHttp.delete({ url: '/freight/index/delete', params: { id } });
};

export const importIndex = (file: File) => {
  const formData = new FormData();
  formData.append('file', file);
  return defHttp.post({ url: '/freight/index/importExcel', data: formData }, { isTransformResponse: false });
};

export const exportIndex = (params: IndexParams) => {
  return defHttp.get({ url: '/freight/index/exportXls', params, responseType: 'blob' });
};
