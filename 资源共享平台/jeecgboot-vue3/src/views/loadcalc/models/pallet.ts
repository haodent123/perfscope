export interface Pallet {
  id: string
  name: string
  type: 'EUR' | 'US' | 'custom'
  dimensions: {
    length: number
    width: number
    height: number
  }
  maxLoadingHeight: number
  payload: number
  selfWeight: number
}

export const STANDARD_PALLETS: Pallet[] = [
  {
    id: 'EPAL1_200',
    name: '欧洲木托盘 (EPAL 1 200CM)',
    type: 'EUR',
    dimensions: { length: 120, width: 80, height: 16 },
    maxLoadingHeight: 200,
    payload: 1500,
    selfWeight: 25,
  },
  {
    id: 'EPAL1_144',
    name: '欧洲木托盘 (EPAL 1 144CM)',
    type: 'EUR',
    dimensions: { length: 120, width: 80, height: 16 },
    maxLoadingHeight: 144,
    payload: 1000,
    selfWeight: 25,
  },
  {
    id: 'EUR_PLASTIC',
    name: '欧洲塑料托盘',
    type: 'EUR',
    dimensions: { length: 120, width: 80, height: 16 },
    maxLoadingHeight: 200,
    payload: 1300,
    selfWeight: 18,
  },
  {
    id: 'EPAL6',
    name: '1/2 欧洲托盘 (EPAL 6)',
    type: 'EUR',
    dimensions: { length: 60, width: 80, height: 16 },
    maxLoadingHeight: 200,
    payload: 1300,
    selfWeight: 15,
  },
  {
    id: 'EPAL3',
    name: '木托盘 120x100cm (EPAL 3)',
    type: 'EUR',
    dimensions: { length: 120, width: 100, height: 16 },
    maxLoadingHeight: 200,
    payload: 1500,
    selfWeight: 30,
  },
  {
    id: 'EPAL_CP5',
    name: 'EPAL CP5 托盘',
    type: 'EUR',
    dimensions: { length: 76, width: 114, height: 13.8 },
    maxLoadingHeight: 200,
    payload: 1000,
    selfWeight: 25,
  },
  {
    id: 'US_48x40',
    name: '美国托盘 48x40 英寸',
    type: 'US',
    dimensions: { length: 121.925, width: 101.62, height: 13.975 },
    maxLoadingHeight: 198.125,
    payload: 1133.985,
    selfWeight: 15.8758,
  },
]
