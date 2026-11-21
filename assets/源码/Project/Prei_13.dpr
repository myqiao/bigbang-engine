program Prei_13;

uses
  Forms,
  Rei_13 in 'REI_13.PAS' {Rei40_13};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_13, Rei40_13);
  Application.Run;
end.
