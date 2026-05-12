import { defHttp } from '/@/utils/http/axios';

export interface CustomerParams {
  customerName?: string;
  customerCode?: string;
  customerType?: string;
  pageNo?: number;
  pageSize?: number;
}

export const getCustomerList = (params: CustomerParams) => {
  return defHttp.get({ url: '/freight/customer/list', params });
};

export const addCustomer = (data: any) => {
  return defHttp.post({ url: '/freight/customer/add', data });
};

export const editCustomer = (data: any) => {
  return defHttp.put({ url: '/freight/customer/edit', data });
};

export const deleteCustomer = (id: string) => {
  return defHttp.delete({ url: '/freight/customer/delete', params: { id } });
};
