import { defHttp } from '/@/utils/http/axios';

export interface CollectionConfigParams {
  indexName?: string;
  enabled?: number;
  pageNo?: number;
  pageSize?: number;
}

export const getCollectionConfigList = (params: CollectionConfigParams) => {
  return defHttp.get({ url: '/freight/collectionConfig/list', params });
};

export const addCollectionConfig = (data: any) => {
  return defHttp.post({ url: '/freight/collectionConfig/add', data });
};

export const editCollectionConfig = (data: any) => {
  return defHttp.put({ url: '/freight/collectionConfig/edit', data });
};

export const deleteCollectionConfig = (id: string) => {
  return defHttp.delete({ url: '/freight/collectionConfig/delete', params: { id } });
};

export const triggerCollection = (indexName: string) => {
  return defHttp.get({ url: `/freight/collectionConfig/trigger/${indexName}` });
};

export const exportCollectionConfig = (params: CollectionConfigParams) => {
  return defHttp.get({ url: '/freight/collectionConfig/exportXls', params, responseType: 'blob' });
};
